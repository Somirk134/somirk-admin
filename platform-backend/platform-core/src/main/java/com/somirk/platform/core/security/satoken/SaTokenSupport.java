package com.somirk.platform.core.security.satoken;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.monitor.support.MonitorSupport;
import com.somirk.platform.core.system.support.ClientIpSupport;
import com.somirk.platform.shared.session.SessionAttributes;
import jakarta.servlet.http.HttpServletRequest;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public final class SaTokenSupport {
    private SaTokenSupport() {
    }

    public static String login(PlatformUserDetails principal, HttpServletRequest request) {
        StpUtil.login(principal.getUserId().toString());
        bindLoginMetadata(principal, request);
        return StpUtil.getTokenValue();
    }

    public static void bindLoginMetadata(PlatformUserDetails principal, HttpServletRequest request) {
        var ip = ClientIpSupport.resolve(request);
        var userAgent = request.getHeader("User-Agent");
        var browser = MonitorSupport.parseBrowser(userAgent);
        var os = MonitorSupport.parseOs(userAgent);
        var loginLocation = MonitorSupport.resolveLoginLocation(ip);
        var loginTime = MonitorSupport.formatMonitorDateTime(Instant.now());

        SaSession session = StpUtil.getTokenSession();
        session.set(SessionAttributes.USER_ID, principal.getUserId().toString());
        session.set(SessionAttributes.LOGIN_NAME, principal.getUsername());
        session.set(SessionAttributes.DEPT_NAME, "-");
        session.set(SessionAttributes.LOGIN_IP, ip);
        session.set(SessionAttributes.LOGIN_LOCATION, loginLocation);
        session.set(SessionAttributes.BROWSER, browser);
        session.set(SessionAttributes.OS, os);
        session.set(SessionAttributes.LOGIN_TIME, loginTime);
    }

    public static Optional<UUID> currentUserId() {
        try {
            if (!StpUtil.isLogin()) {
                return Optional.empty();
            }
            return Optional.of(UUID.fromString(StpUtil.getLoginIdAsString()));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    public static String readSessionText(SaSession session, String key) {
        Object value = session.get(key);
        return value == null ? "" : String.valueOf(value);
    }
}
