package com.somirk.platform.core.security;

import com.somirk.platform.core.identity.security.PlatformLoginFailureHandler;
import com.somirk.platform.core.identity.security.PlatformLoginSuccessHandler;
import com.somirk.platform.shared.api.TraceId;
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
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Configuration
public class SecurityConfiguration {
    private static final Logger log = LoggerFactory.getLogger(SecurityConfiguration.class);
    @Bean
    @Order(2)
    SecurityFilterChain platformSecurity(
            HttpSecurity http,
            PlatformLoginSuccessHandler loginSuccessHandler,
            PlatformLoginFailureHandler loginFailureHandler) throws Exception {
        // 与前端 mock 结构一致：headerName + token；header 名与 Spring 默认 X-XSRF-TOKEN 对齐
        var csrf = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrf.setCookieName("XSRF-TOKEN");
        csrf.setHeaderName("X-XSRF-TOKEN");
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
                        "/api/v1/auth/register/config")
                .permitAll()
                .anyRequest().authenticated())
            .csrf(configurer -> configurer
                    .csrfTokenRepository(csrf)
                    .csrfTokenRequestHandler(csrfRequestHandler))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .addFilterBefore(new TraceIdFilter(), SecurityContextHolderFilter.class)
            .exceptionHandling(ex -> ex
                    .authenticationEntryPoint((request, response, authException) -> {
                        log.warn("未登录访问: {} {}", request.getMethod(), request.getRequestURI());
                        writeProblem(response, HttpServletResponse.SC_UNAUTHORIZED, "未登录");
                    })
                    .accessDeniedHandler((request, response, accessDeniedException) -> {
                        log.warn("权限不足: {} {} ({})", request.getMethod(), request.getRequestURI(),
                                accessDeniedException.getMessage());
                        writeProblem(response, HttpServletResponse.SC_FORBIDDEN, "权限不足");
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
                // 与 mock 一致：data 为 null
                response.getWriter().write("{\"data\":null,\"traceId\":\"" + TraceId.current()
                        + "\",\"timestamp\":\"" + Instant.now() + "\"}");
            }));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    private static void writeProblem(HttpServletResponse response, int status, String detail) throws java.io.IOException {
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
