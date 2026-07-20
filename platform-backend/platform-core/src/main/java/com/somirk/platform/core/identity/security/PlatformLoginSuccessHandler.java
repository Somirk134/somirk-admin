package com.somirk.platform.core.identity.security;

import cn.dev33.satoken.stp.StpUtil;
import com.somirk.platform.core.auth.lock.LoginLockService;
import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.monitor.support.MonitorSupport;
import com.somirk.platform.core.security.satoken.SaTokenDynamicConfigurer;
import com.somirk.platform.core.system.service.LogRecordService;
import com.somirk.platform.core.system.support.ClientIpSupport;
import com.somirk.platform.shared.api.TraceId;
import com.somirk.platform.shared.session.SessionAttributes;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class PlatformLoginSuccessHandler implements AuthenticationSuccessHandler {
    private static final Logger log = LoggerFactory.getLogger(PlatformLoginSuccessHandler.class);

    private final LogRecordService logRecordService;
    private final LoginLockService loginLockService;
    private final SaTokenDynamicConfigurer saTokenDynamicConfigurer;

    public PlatformLoginSuccessHandler(
            LogRecordService logRecordService,
            LoginLockService loginLockService,
            SaTokenDynamicConfigurer saTokenDynamicConfigurer) {
        this.logRecordService = logRecordService;
        this.loginLockService = loginLockService;
        this.saTokenDynamicConfigurer = saTokenDynamicConfigurer;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException {
        var principal = (PlatformUserDetails) authentication.getPrincipal();
        try {
            loginLockService.onSuccess(principal.getUsername());
        } catch (Exception ex) {
            log.error("登录成功计数清除失败 user={}", principal.getUsername(), ex);
        }
        try {
            saTokenDynamicConfigurer.apply();
            StpUtil.login(principal.getUserId().toString());
            response.setHeader(StpUtil.getTokenName(), StpUtil.getTokenValue());
        } catch (Exception ex) {
            log.warn("Sa-Token 登录写入失败 user={} err={}", principal.getUsername(), ex.getMessage());
        }
        var session = request.getSession(true);
        var ip = ClientIpSupport.resolve(request);
        var userAgent = request.getHeader("User-Agent");
        var browser = MonitorSupport.parseBrowser(userAgent);
        var os = MonitorSupport.parseOs(userAgent);
        var loginLocation = MonitorSupport.resolveLoginLocation(ip);
        var loginTime = MonitorSupport.formatMonitorDateTime(Instant.now());
        session.setAttribute(SessionAttributes.USER_ID, principal.getUserId().toString());
        session.setAttribute(SessionAttributes.LOGIN_NAME, principal.getUsername());
        session.setAttribute(SessionAttributes.DEPT_NAME, "-");
        session.setAttribute(SessionAttributes.LOGIN_IP, ip);
        session.setAttribute(SessionAttributes.LOGIN_LOCATION, loginLocation);
        session.setAttribute(SessionAttributes.BROWSER, browser);
        session.setAttribute(SessionAttributes.OS, os);
        session.setAttribute(SessionAttributes.LOGIN_TIME, loginTime);

        log.info("登录成功 user={} ip={} location={} browser={} os={} traceId={}",
                principal.getUsername(), ip, loginLocation, browser, os, TraceId.current());

        try {
            logRecordService.recordLogin(principal.getUsername(), ip, true, "登录成功", loginLocation, browser, os);
        } catch (Exception ex) {
            log.error("登录审计入库失败 user={} ip={}", principal.getUsername(), ip, ex);
        }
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
