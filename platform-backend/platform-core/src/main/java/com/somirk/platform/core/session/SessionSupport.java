package com.somirk.platform.core.session;

import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.shared.session.SessionAttributes;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;

import java.util.UUID;

public final class SessionSupport {
    private SessionSupport() {
    }

    public static UUID requireUserId(HttpServletRequest request, Authentication authentication) {
        var session = request.getSession(false);
        if (session != null) {
            var userId = coerceUuid(session.getAttribute(SessionAttributes.USER_ID));
            if (userId != null) {
                return userId;
            }
        }
        if (authentication != null && authentication.getPrincipal() instanceof PlatformUserDetails principal) {
            bindUser(request.getSession(true), principal.getUserId());
            return principal.getUserId();
        }
        throw new IllegalStateException("当前会话未绑定用户");
    }

    public static void bindUser(HttpSession session, UUID userId) {
        session.setAttribute(SessionAttributes.USER_ID, userId.toString());
    }

    private static UUID coerceUuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof String text && !text.isBlank()) {
            return UUID.fromString(text);
        }
        return null;
    }
}
