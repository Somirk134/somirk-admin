package com.somirk.platform.core.identity.security;

import com.somirk.platform.core.system.service.LogRecordService;
import com.somirk.platform.core.system.support.ClientIpSupport;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class PlatformLoginFailureHandler implements AuthenticationFailureHandler {
    private final LogRecordService logRecordService;

    public PlatformLoginFailureHandler(LogRecordService logRecordService) {
        this.logRecordService = logRecordService;
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        var username = request.getParameter("username");
        logRecordService.recordLogin(username, ClientIpSupport.resolve(request), false, "用户名或密码错误");
        response.sendRedirect("/login?error");
    }
}
