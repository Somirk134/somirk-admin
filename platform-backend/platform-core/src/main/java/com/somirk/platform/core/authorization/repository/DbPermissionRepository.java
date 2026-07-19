package com.somirk.platform.core.authorization.repository;

import com.somirk.platform.core.authorization.mapper.PermissionMapper;
import com.somirk.platform.core.authorization.model.PermissionGrant;
import com.somirk.platform.core.authorization.model.PermissionType;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class DbPermissionRepository implements PermissionRepository {
    private final PermissionMapper permissionMapper;

    public DbPermissionRepository(PermissionMapper permissionMapper) {
        this.permissionMapper = permissionMapper;
    }

    @Override
    public List<PermissionGrant> findGrantsByUserAndTenant(UUID userId, UUID tenantId) {
        return permissionMapper.findGrantsByUserAndTenant(userId, tenantId).stream()
                .map(row -> new PermissionGrant(row.code(), PermissionType.valueOf(row.type())))
                .toList();
    }
}
