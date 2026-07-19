package com.somirk.platform.core.identity.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.IdentityPermissionMapper;
import com.somirk.platform.core.identity.mapper.SysTenantMapper;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.identity.model.TenantSummary;
import com.somirk.platform.core.identity.model.UserProfile;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class IdentityService {
    private final SysUserMapper userMapper;
    private final SysTenantMapper tenantMapper;
    private final IdentityPermissionMapper permissionMapper;

    public IdentityService(
            SysUserMapper userMapper,
            SysTenantMapper tenantMapper,
            IdentityPermissionMapper permissionMapper) {
        this.userMapper = userMapper;
        this.tenantMapper = tenantMapper;
        this.permissionMapper = permissionMapper;
    }

    public Optional<SysUser> findActiveUserByUsername(String username) {
        return Optional.ofNullable(userMapper.selectOneByQuery(QueryWrapper.create()
                .where("username = ?", username)
                .and("status = ?", "ACTIVE")));
    }

    public Optional<SysUser> findActiveUserById(UUID userId) {
        return Optional.ofNullable(userMapper.selectOneByQuery(QueryWrapper.create()
                .where("id = ?", userId)
                .and("status = ?", "ACTIVE")));
    }

    public UserProfile requireUserProfile(UUID userId) {
        return findActiveUserById(userId)
                .map(user -> new UserProfile(user.getId(), user.getUsername(), user.getDisplayName(), user.getEmail()))
                .orElseThrow(() -> new IllegalStateException("会话用户不存在或已停用"));
    }

    public List<TenantSummary> listUserTenants(UUID userId) {
        return tenantMapper.selectActiveTenantsByUserId(userId).stream()
                .map(tenant -> new TenantSummary(tenant.getId(), tenant.getCode(), tenant.getName()))
                .toList();
    }

    public UUID resolvePrimaryTenantId(UUID userId) {
        return listUserTenants(userId).stream()
                .findFirst()
                .map(TenantSummary::id)
                .orElseThrow(() -> new IllegalStateException("当前用户未加入任何可用租户"));
    }

    public boolean isTenantMember(UUID userId, UUID tenantId) {
        return permissionMapper.countActiveMembership(userId, tenantId) > 0;
    }
}
