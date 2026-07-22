package com.somirk.platform.core.identity.security;

import com.somirk.platform.core.auth.lock.LoginLockService;
import com.somirk.platform.core.monitor.support.MonitorSupport;
import com.somirk.platform.core.security.ApiProblemWriter;
import com.somirk.platform.core.system.service.LogRecordService;
import com.somirk.platform.core.system.support.ClientIpSupport;
import com.somirk.platform.shared.api.ErrorCode;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class PlatformLoginFailureHandler implements AuthenticationFailureHandler {
    private static final Logger log = LoggerFactory.getLogger(PlatformLoginFailureHandler.class);

    private final LogRecordService logRecordService;
    private final LoginLockService loginLockService;
    private final ApiProblemWriter apiProblemWriter;

    public PlatformLoginFailureHandler(
            LogRecordService logRecordService,
            LoginLockService loginLockService,
            ApiProblemWriter apiProblemWriter) {
        this.logRecordService = logRecordService;
        this.loginLockService = loginLockService;
        this.apiProblemWriter = apiProblemWriter;
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException {
        var username = request.getParameter("username");
        try {
            loginLockService.onFailure(username);
        } catch (Exception ex) {
            log.error("登录失败计数更新失败 user={}", username, ex);
        }
        var message = resolveMessage(exception);
        var ip = ClientIpSupport.resolve(request);
        var userAgent = request.getHeader("User-Agent");
        var browser = MonitorSupport.parseBrowser(userAgent);
        var os = MonitorSupport.parseOs(userAgent);
        var loginLocation = MonitorSupport.resolveLoginLocation(ip);

        log.warn("登录失败 user={} ip={} reason={} traceId={}", username, ip, message, TraceId.current());

        try {
            logRecordService.recordLogin(username, ip, false, message, loginLocation, browser, os);
        } catch (Exception ex) {
            log.error("登录失败审计入库失败 user={} ip={}", username, ip, ex);
        }
        writeJson(response, message);
    }

    static String resolveMessage(AuthenticationException exception) {
        var message = exception.getMessage();
        if (message != null && !message.isBlank()) {
            return message;
        }
        return "用户名或密码错误";
    }

    public void writeJson(HttpServletResponse response, String detail) throws IOException {
        apiProblemWriter.writeProblem(response, ErrorCode.LOGIN_FAILED, detail);
    }
}
