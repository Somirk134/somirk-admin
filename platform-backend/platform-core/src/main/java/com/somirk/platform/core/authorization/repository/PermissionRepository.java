package com.somirk.platform.core.authorization.repository;

import com.somirk.platform.core.authorization.model.PermissionGrant;

import java.util.List;
import java.util.UUID;

public interface PermissionRepository {
    List<PermissionGrant> findGrantsByUserAndTenant(UUID userId, UUID tenantId);
}
