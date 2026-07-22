package com.somirk.platform.core.session;

import com.somirk.platform.shared.api.ApiExceptions;

import cn.dev33.satoken.stp.StpUtil;
import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.security.satoken.SaTokenSupport;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;

import java.util.UUID;

public final class SessionSupport {
    private SessionSupport() {
    }

    public static UUID requireUserId(HttpServletRequest request, Authentication authentication) {
        var tokenUserId = SaTokenSupport.currentUserId();
        if (tokenUserId.isPresent()) {
            return tokenUserId.get();
        }
        if (authentication != null && authentication.getPrincipal() instanceof PlatformUserDetails principal) {
            return principal.getUserId();
        }
        throw ApiExceptions.conflict("当前会话未绑定用户");
    }

    public static void logoutCurrent() {
        try {
            if (StpUtil.isLogin()) {
                StpUtil.logout();
            }
        } catch (Exception ignored) {
            // no-op
        }
    }
}
