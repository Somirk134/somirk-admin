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

    public boolean hasPermission(UUID userId, String permissionCode) {
        return resolveCodes(userId).contains(permissionCode);
    }

    public boolean hasAnyPermission(UUID userId, String... permissionCodes) {
        var granted = resolveCodes(userId);
        for (var code : permissionCodes) {
            if (granted.contains(code)) {
                return true;
            }
        }
        return false;
    }

    public Set<String> resolveCodes(UUID userId) {
        return permissionResolver.resolveCodes(userId);
    }

    public List<PermissionGrant> resolveGrants(UUID userId) {
        return permissionResolver.resolveGrants(userId);
    }

    public List<PermissionGrant> resolveGrantsByType(UUID userId, PermissionType type) {
        return resolveGrants(userId).stream()
                .filter(grant -> grant.type() == type)
                .toList();
    }

    public void invalidate(UUID userId) {
        permissionResolver.invalidate(userId);
        eventPublisher.publishEvent(new PermissionChangedEvent(userId));
    }
}
