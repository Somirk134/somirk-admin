package com.somirk.platform.core.identity.security;

import com.somirk.platform.core.monitor.support.MonitorSupport;
import com.somirk.platform.core.system.service.LogRecordService;
import com.somirk.platform.core.system.support.ClientIpSupport;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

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
        var message = resolveMessage(exception);
        var ip = ClientIpSupport.resolve(request);
        var userAgent = request.getHeader("User-Agent");
        logRecordService.recordLogin(
                username,
                ip,
                false,
                message,
                MonitorSupport.resolveLoginLocation(ip),
                MonitorSupport.parseBrowser(userAgent),
                MonitorSupport.parseOs(userAgent));
        writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, message);
    }

    static String resolveMessage(AuthenticationException exception) {
        var message = exception.getMessage();
        if (message != null && !message.isBlank()) {
            return message;
        }
        return "用户名或密码错误";
    }

    static void writeJson(HttpServletResponse response, int status, String detail) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        var escaped = detail.replace("\\", "\\\\").replace("\"", "\\\"");
        response.getWriter().write("""
                {"type":"about:blank","title":"登录失败","status":%d,"detail":"%s","traceId":"%s"}
                """.formatted(status, escaped, TraceId.current()));
    }
}
