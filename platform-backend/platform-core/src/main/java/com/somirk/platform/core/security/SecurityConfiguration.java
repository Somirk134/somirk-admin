package com.somirk.platform.core.security;

import com.somirk.platform.core.identity.security.PlatformLoginFailureHandler;
import com.somirk.platform.core.identity.security.PlatformLoginSuccessHandler;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

import java.nio.charset.StandardCharsets;

@Configuration
public class SecurityConfiguration {
    @Bean
    @Order(2)
    SecurityFilterChain platformSecurity(
            HttpSecurity http,
            PlatformLoginSuccessHandler loginSuccessHandler,
            PlatformLoginFailureHandler loginFailureHandler) throws Exception {
        var csrf = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrf.setCookieName("SOMIRK-XSRF-TOKEN");
        csrf.setHeaderName("X-SOMIRK-XSRF-TOKEN");

        http.authorizeHttpRequests(registry -> registry
                .requestMatchers(
                        "/actuator/health",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/api/v1/session/csrf",
                        "/api/v1/auth/register",
                        "/api/v1/auth/register/config")
                .permitAll()
                .anyRequest().authenticated())
            .csrf(configurer -> configurer.csrfTokenRepository(csrf))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .addFilterBefore(new TraceIdFilter(), SecurityContextHolderFilter.class)
            .formLogin(form -> form
                    .loginProcessingUrl("/api/v1/auth/login")
                    .successHandler(loginSuccessHandler)
                    .failureHandler(loginFailureHandler)
                    .permitAll())
            .logout(logout -> logout.logoutUrl("/api/v1/session/logout").logoutSuccessHandler((request, response, authentication) -> {
                response.setStatus(HttpServletResponse.SC_OK);
                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write("{\"data\":{\"authenticated\":false},\"traceId\":\"" + TraceId.current()
                        + "\",\"timestamp\":\"" + java.time.Instant.now() + "\"}");
            }));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
