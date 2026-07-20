package com.somirk.platform.core.identity.security;

import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.system.service.LogRecordService;
import com.somirk.platform.core.system.support.ClientIpSupport;
import com.somirk.platform.shared.api.TraceId;
import com.somirk.platform.shared.session.SessionAttributes;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class PlatformLoginSuccessHandler implements AuthenticationSuccessHandler {
    private final LogRecordService logRecordService;

    public PlatformLoginSuccessHandler(LogRecordService logRecordService) {
        this.logRecordService = logRecordService;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException {
        var principal = (PlatformUserDetails) authentication.getPrincipal();
        var session = request.getSession(true);
        session.setAttribute(SessionAttributes.USER_ID, principal.getUserId());
        logRecordService.recordLogin(principal.getUsername(), ClientIpSupport.resolve(request), true, "登录成功");
        writeJson(response, principal);
    }

    private void writeJson(HttpServletResponse response, PlatformUserDetails principal) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        var displayName = principal.getDisplayName() == null ? "" : principal.getDisplayName();
        var email = principal.getEmail() == null ? "" : principal.getEmail();
        response.getWriter().write("""
                {"data":{"authenticated":true,"user":{"id":"%s","username":"%s","displayName":"%s","email":"%s"}},"traceId":"%s","timestamp":"%s"}
                """.formatted(
                principal.getUserId(),
                principal.getUsername(),
                displayName,
                email,
                TraceId.current(),
                Instant.now()));
    }
}
