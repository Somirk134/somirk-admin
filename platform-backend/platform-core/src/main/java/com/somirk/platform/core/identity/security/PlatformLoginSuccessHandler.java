package com.somirk.platform.core.identity.security;

import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.monitor.support.MonitorSupport;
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
        var ip = ClientIpSupport.resolve(request);
        var userAgent = request.getHeader("User-Agent");
        var browser = MonitorSupport.parseBrowser(userAgent);
        var os = MonitorSupport.parseOs(userAgent);
        var loginLocation = MonitorSupport.resolveLoginLocation(ip);
        var loginTime = MonitorSupport.formatMonitorDateTime(java.time.Instant.now());
        session.setAttribute(SessionAttributes.USER_ID, principal.getUserId().toString());
        session.setAttribute(SessionAttributes.LOGIN_NAME, principal.getUsername());
        session.setAttribute(SessionAttributes.DEPT_NAME, "-");
        session.setAttribute(SessionAttributes.LOGIN_IP, ip);
        session.setAttribute(SessionAttributes.LOGIN_LOCATION, loginLocation);
        session.setAttribute(SessionAttributes.BROWSER, browser);
        session.setAttribute(SessionAttributes.OS, os);
        session.setAttribute(SessionAttributes.LOGIN_TIME, loginTime);
        logRecordService.recordLogin(principal.getUsername(), ip, true, "登录成功", loginLocation, browser, os);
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
