package com.somirk.platform.core.authorization.resolver;

import com.somirk.platform.core.authorization.cache.PermissionCache;
import com.somirk.platform.core.authorization.model.PermissionGrant;
import com.somirk.platform.core.authorization.model.PermissionSubject;
import com.somirk.platform.core.authorization.repository.PermissionRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class PermissionResolver {
    private final PermissionRepository permissionRepository;
    private final PermissionCache permissionCache;

    public PermissionResolver(PermissionRepository permissionRepository, PermissionCache permissionCache) {
        this.permissionRepository = permissionRepository;
        this.permissionCache = permissionCache;
    }

    public List<PermissionGrant> resolveGrants(UUID userId) {
        var subject = new PermissionSubject(userId);
        var cached = permissionCache.get(subject);
        if (cached.isPresent()) {
            return cached.get();
        }
        var grants = permissionRepository.findGrantsByUser(userId);
        permissionCache.put(subject, grants);
        return grants;
    }

    public Set<String> resolveCodes(UUID userId) {
        return resolveGrants(userId).stream()
                .map(PermissionGrant::code)
                .collect(Collectors.toUnmodifiableSet());
    }

    public void invalidate(UUID userId) {
        permissionCache.evict(new PermissionSubject(userId));
    }
}
