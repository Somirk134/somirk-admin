package com.somirk.platform.core.security;

import com.somirk.platform.core.auth.captcha.LoginCaptchaFilter;
import com.somirk.platform.core.identity.security.PlatformLoginFailureHandler;
import com.somirk.platform.core.identity.security.PlatformLoginSuccessHandler;
import com.somirk.platform.core.monitor.filter.ApiAccessRecordFilter;
import com.somirk.platform.core.security.crypto.ApiCryptoFilter;
import com.somirk.platform.core.security.crypto.ApiCryptoService;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Configuration
public class SecurityConfiguration {
    private static final Logger log = LoggerFactory.getLogger(SecurityConfiguration.class);

    @Bean
    @Order(2)
    SecurityFilterChain platformSecurity(
            HttpSecurity http,
            LoginCaptchaFilter loginCaptchaFilter,
            ApiCryptoFilter apiCryptoFilter,
            ApiAccessRecordFilter apiAccessRecordFilter,
            PlatformLoginSuccessHandler loginSuccessHandler,
            PlatformLoginFailureHandler loginFailureHandler) throws Exception {
        // SPA 从 /session/csrf 取 token 放 Header：用 Session 存 CSRF，避免 Cookie 与 Header 不一致
        var csrfRepository = new HttpSessionCsrfTokenRepository();
        csrfRepository.setHeaderName("X-XSRF-TOKEN");
        var csrfRequestHandler = new CsrfTokenRequestAttributeHandler();
        csrfRequestHandler.setCsrfRequestAttributeName("_csrf");

        http.authorizeHttpRequests(registry -> registry
                .requestMatchers(
                        "/actuator/health",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/uploads/**",
                        "/api/v1/session/csrf",
                        "/api/v1/auth/register",
                        "/api/v1/auth/register/config",
                        "/api/v1/auth/login/config",
                        "/api/v1/auth/captcha",
                        "/api/v1/auth/captcha/sms",
                        "/api/v1/auth/captcha/slider/check",
                        "/api/v1/auth/oauth/**",
                        "/api/v1/payments/notify/**",
                        "/api/v1/site/branding",
                        "/api/v1/site/crypto-public-key",
                        "/ws/**")
                .permitAll()
                .requestMatchers("/druid/**").authenticated()
                .anyRequest().authenticated())
            .csrf(configurer -> configurer
                    .csrfTokenRepository(csrfRepository)
                    .csrfTokenRequestHandler(csrfRequestHandler)
                    .ignoringRequestMatchers(
                            "/api/v1/payments/notify/**",
                            "/api/v1/auth/oauth/callback/**",
                            "/ws/**",
                            "/druid/**"))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            // 允许同源 iframe 嵌入（SQL/Druid 监控页）；默认 DENY 会导致内嵌空白
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
            .addFilterBefore(new TraceIdFilter(), SecurityContextHolderFilter.class)
            .addFilterBefore(apiCryptoFilter, SecurityContextHolderFilter.class)
            .addFilterAfter(apiAccessRecordFilter, SecurityContextHolderFilter.class)
            .addFilterBefore(loginCaptchaFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(new OncePerRequestFilter() {
                @Override
                protected void doFilterInternal(
                        HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
                        throws ServletException, IOException {
                    var token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
                    if (token != null) {
                        token.getToken();
                    }
                    filterChain.doFilter(request, response);
                }
            }, CsrfFilter.class)
            .exceptionHandling(ex -> ex
                    .authenticationEntryPoint((request, response, authException) -> {
                        log.warn("未登录访问: {} {}", request.getMethod(), request.getRequestURI());
                        writeProblem(response, HttpServletResponse.SC_UNAUTHORIZED, "未登录");
                    })
                    .accessDeniedHandler((request, response, accessDeniedException) -> {
                        var detail = accessDeniedException.getMessage() == null ? "" : accessDeniedException.getMessage();
                        var msg = detail.toLowerCase().contains("csrf") ? "CSRF校验失败，请刷新页面后重试" : "权限不足";
                        log.warn("{}: {} {} ({})", msg, request.getMethod(), request.getRequestURI(), detail);
                        writeProblem(response, HttpServletResponse.SC_FORBIDDEN, msg);
                    }))
            .formLogin(form -> form
                    .loginProcessingUrl("/api/v1/auth/login")
                    .successHandler(loginSuccessHandler)
                    .failureHandler(loginFailureHandler)
                    .permitAll())
            .logout(logout -> logout.logoutUrl("/api/v1/session/logout").logoutSuccessHandler((request, response, authentication) -> {
                response.setStatus(HttpServletResponse.SC_OK);
                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write("{\"data\":null,\"traceId\":\"" + TraceId.current()
                        + "\",\"timestamp\":\"" + Instant.now() + "\"}");
            }));
        return http.build();
    }

    @Bean
    ApiCryptoFilter apiCryptoFilter(ApiCryptoService apiCryptoService) {
        return new ApiCryptoFilter(apiCryptoService);
    }

    @Bean
    org.springframework.boot.web.servlet.FilterRegistrationBean<ApiAccessRecordFilter> disableApiAccessServletFilter(
            ApiAccessRecordFilter filter) {
        var registration = new org.springframework.boot.web.servlet.FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    private static void writeProblem(HttpServletResponse response, int status, String detail) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        var escaped = detail.replace("\\", "\\\\").replace("\"", "\\\"");
        var title = status == HttpServletResponse.SC_FORBIDDEN ? "Forbidden" : "Unauthorized";
        response.getWriter().write("""
                {"type":"about:blank","title":"%s","status":%d,"detail":"%s","traceId":"%s"}
                """.formatted(title, status, escaped, TraceId.current()));
    }
}
