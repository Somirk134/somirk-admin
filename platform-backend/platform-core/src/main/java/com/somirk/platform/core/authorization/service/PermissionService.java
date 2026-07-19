package com.somirk.platform.core.authorization.service;

import com.somirk.platform.core.authorization.event.PermissionChangedEvent;
import com.somirk.platform.core.authorization.model.PermissionGrant;
import com.somirk.platform.core.authorization.model.PermissionType;
import com.somirk.platform.core.authorization.resolver.PermissionResolver;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class PermissionService {
    private final PermissionResolver permissionResolver;
    private final ApplicationEventPublisher eventPublisher;

    public PermissionService(PermissionResolver permissionResolver, ApplicationEventPublisher eventPublisher) {
        this.permissionResolver = permissionResolver;
        this.eventPublisher = eventPublisher;
    }

    public boolean hasPermission(UUID userId, UUID tenantId, String permissionCode) {
        return resolveCodes(userId, tenantId).contains(permissionCode);
    }

    public boolean hasAnyPermission(UUID userId, UUID tenantId, String... permissionCodes) {
        var granted = resolveCodes(userId, tenantId);
        for (var code : permissionCodes) {
            if (granted.contains(code)) {
                return true;
            }
        }
        return false;
    }

    public Set<String> resolveCodes(UUID userId, UUID tenantId) {
        return permissionResolver.resolveCodes(userId, tenantId);
    }

    public List<PermissionGrant> resolveGrants(UUID userId, UUID tenantId) {
        return permissionResolver.resolveGrants(userId, tenantId);
    }

    public List<PermissionGrant> resolveGrantsByType(UUID userId, UUID tenantId, PermissionType type) {
        return resolveGrants(userId, tenantId).stream()
                .filter(grant -> grant.type() == type)
                .toList();
    }

    public void invalidate(UUID userId, UUID tenantId) {
        permissionResolver.invalidate(userId, tenantId);
        eventPublisher.publishEvent(new PermissionChangedEvent(userId, tenantId));
    }
}
