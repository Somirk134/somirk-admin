package com.somirk.platform.core.authorization.cache;

import com.somirk.platform.core.authorization.model.PermissionGrant;
import com.somirk.platform.core.authorization.model.PermissionSubject;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PermissionCache {
    Optional<List<PermissionGrant>> get(PermissionSubject subject);

    void put(PermissionSubject subject, List<PermissionGrant> grants);

    void evict(PermissionSubject subject);

    void evictByUser(UUID userId);

    void clear();
}
