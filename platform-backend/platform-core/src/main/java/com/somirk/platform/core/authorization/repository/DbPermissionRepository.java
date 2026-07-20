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
    public List<PermissionGrant> findGrantsByUser(UUID userId) {
        return permissionMapper.findGrantsByUser(userId.toString()).stream()
                .map(row -> new PermissionGrant(row.code(), PermissionType.valueOf(row.type())))
                .toList();
    }
}
