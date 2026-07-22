package com.somirk.platform.core.security;

import com.somirk.platform.core.auth.captcha.LoginCaptchaFilter;
import com.somirk.platform.core.identity.security.PlatformLoginFailureHandler;
import com.somirk.platform.core.identity.security.PlatformLoginSuccessHandler;
import com.somirk.platform.core.monitor.filter.ApiAccessRecordFilter;
import com.somirk.platform.core.security.crypto.ApiCryptoFilter;
import com.somirk.platform.core.security.crypto.ApiCryptoService;
import com.somirk.platform.core.security.satoken.SaTokenAuthBridgeFilter;
import com.somirk.platform.core.session.SessionSupport;
import com.somirk.platform.shared.api.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.SecurityContextHolderFilter;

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
            SaTokenAuthBridgeFilter saTokenAuthBridgeFilter,
            PlatformLoginSuccessHandler loginSuccessHandler,
            PlatformLoginFailureHandler loginFailureHandler,
            ApiProblemWriter apiProblemWriter) throws Exception {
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
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
            .addFilterBefore(new TraceIdFilter(), SecurityContextHolderFilter.class)
            .addFilterBefore(apiCryptoFilter, SecurityContextHolderFilter.class)
            .addFilterAfter(apiAccessRecordFilter, SecurityContextHolderFilter.class)
            .addFilterBefore(saTokenAuthBridgeFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(loginCaptchaFilter, UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(ex -> ex
                    .authenticationEntryPoint((request, response, authException) -> {
                        log.warn("未登录访问: {} {}", request.getMethod(), request.getRequestURI());
                        apiProblemWriter.writeProblem(response, ErrorCode.UNAUTHORIZED, ErrorCode.UNAUTHORIZED.title());
                    })
                    .accessDeniedHandler((request, response, accessDeniedException) -> {
                        var detail = accessDeniedException.getMessage() == null ? "" : accessDeniedException.getMessage();
                        log.warn("权限不足: {} {} ({})", request.getMethod(), request.getRequestURI(), detail);
                        apiProblemWriter.writeProblem(response, ErrorCode.FORBIDDEN, ErrorCode.FORBIDDEN.title());
                    }))
            .formLogin(form -> form
                    .loginProcessingUrl("/api/v1/auth/login")
                    .successHandler(loginSuccessHandler)
                    .failureHandler(loginFailureHandler)
                    .permitAll())
            .logout(logout -> logout
                    .logoutUrl("/api/v1/session/logout")
                    .logoutSuccessHandler((request, response, authentication) -> {
                        SessionSupport.logoutCurrent();
                        apiProblemWriter.writeSuccess(response, null);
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
}
