package com.somirk.platform.core.auth.captcha;

import com.somirk.platform.shared.api.ApiExceptions;
import com.somirk.platform.shared.api.BusinessException;

import com.somirk.platform.core.auth.lock.LoginLockService;
import com.somirk.platform.core.auth.support.AuthConfigSupport;
import com.somirk.platform.core.identity.security.PlatformLoginFailureHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class LoginCaptchaFilter extends OncePerRequestFilter {
    private static final String LOGIN_PATH = "/api/v1/auth/login";

    private final AuthConfigSupport authConfigSupport;
    private final CaptchaService captchaService;
    private final LoginLockService loginLockService;
    private final PlatformLoginFailureHandler loginFailureHandler;

    public LoginCaptchaFilter(
            AuthConfigSupport authConfigSupport,
            CaptchaService captchaService,
            LoginLockService loginLockService,
            PlatformLoginFailureHandler loginFailureHandler) {
        this.authConfigSupport = authConfigSupport;
        this.captchaService = captchaService;
        this.loginLockService = loginLockService;
        this.loginFailureHandler = loginFailureHandler;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!isLoginPost(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            var config = authConfigSupport.loginConfig();
            if (config.captchaEnabled()) {
                var captchaId = request.getParameter("captchaId");
                var captchaCode = firstNonBlank(request.getParameter("captcha"), request.getParameter("captchaCode"));
                captchaService.verifyOrThrow(captchaId, captchaCode);
            }
            loginLockService.assertNotLocked(request.getParameter("username"));
            filterChain.doFilter(request, response);
        } catch (BusinessException exception) {
            var message = exception.getMessage();
            loginFailureHandler.writeJson(
                    response,
                    message == null || message.isBlank() ? "登录请求无效" : message);
        }
    }

    private static boolean isLoginPost(HttpServletRequest request) {
        return "POST".equalsIgnoreCase(request.getMethod()) && LOGIN_PATH.equals(request.getRequestURI());
    }

    private static String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second;
    }
}
