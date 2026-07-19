package com.somirk.platform.core.authorization;

import com.somirk.platform.core.authorization.service.PermissionService;
import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.shared.context.TenantContext;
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
        var subject = currentSubject();
        if (subject == null) {
            return false;
        }
        return permissionService.hasPermission(subject.userId(), subject.tenantId(), permissionCode);
    }

    public boolean any(String... permissionCodes) {
        var subject = currentSubject();
        if (subject == null) {
            return false;
        }
        return permissionService.hasAnyPermission(subject.userId(), subject.tenantId(), permissionCodes);
    }

    private Subject currentSubject() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof PlatformUserDetails principal)) {
            return null;
        }
        return TenantContext.currentTenantId()
                .map(tenantId -> new Subject(principal.getUserId(), tenantId))
                .orElse(null);
    }

    private record Subject(UUID userId, UUID tenantId) {
    }
}
