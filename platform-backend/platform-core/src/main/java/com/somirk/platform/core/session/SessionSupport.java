package com.somirk.platform.core.session;

import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.identity.service.IdentityService;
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
            var sessionUserId = session.getAttribute(SessionAttributes.USER_ID);
            if (sessionUserId instanceof UUID userId) {
                return userId;
            }
        }
        if (authentication != null && authentication.getPrincipal() instanceof PlatformUserDetails principal) {
            bindUser(request.getSession(true), principal.getUserId());
            return principal.getUserId();
        }
        throw new IllegalStateException("当前会话未绑定用户");
    }

    public static UUID resolveTenantId(HttpServletRequest request, UUID userId, IdentityService identityService) {
        var session = request.getSession(true);
        var tenantId = session.getAttribute(SessionAttributes.TENANT_ID);
        if (tenantId instanceof UUID value) {
            return value;
        }
        var primaryTenantId = identityService.resolvePrimaryTenantId(userId);
        bindTenant(session, primaryTenantId);
        return primaryTenantId;
    }

    public static void bindUser(HttpSession session, UUID userId) {
        session.setAttribute(SessionAttributes.USER_ID, userId);
    }

    public static void bindTenant(HttpSession session, UUID tenantId) {
        session.setAttribute(SessionAttributes.TENANT_ID, tenantId);
    }
}
