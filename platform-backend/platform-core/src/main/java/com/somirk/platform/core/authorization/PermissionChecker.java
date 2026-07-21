package com.somirk.platform.core.authorization;

import com.somirk.platform.core.authorization.service.PermissionService;
import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.security.satoken.SaTokenSupport;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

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
        return SaTokenSupport.currentUserId().orElse(null);
    }
}
