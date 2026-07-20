package com.somirk.platform.core.authorization;

import com.somirk.platform.core.authorization.service.PermissionService;
import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.shared.session.SessionAttributes;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

@Component("permission")
public class PermissionChecker {
    private final PermissionService permissionService;

    public PermissionChecker(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    public boolean check(String permissionCode) {
        var userId = currentUserId();
        return userId != null && permissionService.hasPermission(userId, permissionCode);
    }

    public boolean any(String... permissionCodes) {
        var userId = currentUserId();
        return userId != null && permissionService.hasAnyPermission(userId, permissionCodes);
    }

    private UUID currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof PlatformUserDetails principal) {
            return principal.getUserId();
        }
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            HttpSession session = servletAttrs.getRequest().getSession(false);
            if (session != null) {
                return coerceUuid(session.getAttribute(SessionAttributes.USER_ID));
            }
        }
        return null;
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
