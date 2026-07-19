package com.somirk.platform.core.authorization.cache;

import com.somirk.platform.core.authorization.model.PermissionGrant;
import com.somirk.platform.core.authorization.model.PermissionSubject;

import java.util.List;
import java.util.Optional;

public interface PermissionCache {
    Optional<List<PermissionGrant>> get(PermissionSubject subject);

    void put(PermissionSubject subject, List<PermissionGrant> grants);

    void evict(PermissionSubject subject);

    void evictByUser(java.util.UUID userId);

    void evictByTenant(java.util.UUID tenantId);

    void clear();
}
