package com.somirk.platform.core.system.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.navigation.entity.SysNavigation;
import com.somirk.platform.core.navigation.mapper.SysNavigationMapper;
import com.somirk.platform.core.navigation.model.NavigationItem;
import com.somirk.platform.core.navigation.support.NavigationTreeBuilder;
import com.somirk.platform.core.session.SessionController;
import com.somirk.platform.core.system.entity.SysDept;
import com.somirk.platform.core.system.mapper.SysDeptMapper;
import com.somirk.platform.core.system.mapper.SystemQueryMapper;
import com.somirk.platform.core.system.model.DeptSaveRequest;
import com.somirk.platform.core.system.model.MenuSaveRequest;
import com.somirk.platform.core.system.model.RoleSaveRequest;
import com.somirk.platform.core.system.model.UserSaveRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SystemAdminService {
    private static final UUID DEMO_TENANT_ID = SessionController.DEFAULT_TENANT_ID;

    private final SystemQueryMapper queryMapper;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final SysNavigationMapper navigationMapper;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public SystemAdminService(
            SystemQueryMapper queryMapper,
            SysUserMapper userMapper,
            SysDeptMapper deptMapper,
            SysNavigationMapper navigationMapper,
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder) {
        this.queryMapper = queryMapper;
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.navigationMapper = navigationMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Map<String, Object>> listUsers() {
        return queryMapper.selectUsers().stream().<Map<String, Object>>map(row -> {
            var copy = new HashMap<String, Object>(row);
            var userId = (UUID) row.get("id");
            copy.put("roleIds", queryMapper.selectRoleIdsByUserId(userId));
            return copy;
        }).toList();
    }

    @Transactional
    public UUID createUser(UserSaveRequest request) {
        if (userMapper.selectOneByQuery(QueryWrapper.create().where("username = ?", request.username())) != null) {
            throw new IllegalArgumentException("用户名已存在");
        }
        var userId = UUID.randomUUID();
        var user = new SysUser();
        user.setId(userId);
        user.setUsername(request.username());
        user.setPasswordHash(passwordEncoder.encode(
                request.password() == null || request.password().isBlank() ? "Somirk@2026" : request.password()));
        user.setDisplayName(request.displayName());
        user.setEmail(request.email());
        user.setStatus(request.status() == null ? "ACTIVE" : request.status());
        userMapper.insert(user);
        jdbcTemplate.update("UPDATE sys_user SET dept_id = ? WHERE id = ?", request.deptId(), userId);
        var memberId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO sys_tenant_member(id, tenant_id, user_id, status) VALUES (?, ?, ?, 'ACTIVE')",
                memberId, DEMO_TENANT_ID, userId);
        assignRoles(memberId, request.roleIds());
        return userId;
    }

    @Transactional
    public void updateUser(UUID userId, UserSaveRequest request) {
        var user = userMapper.selectOneById(userId);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        user.setDisplayName(request.displayName());
        user.setEmail(request.email());
        user.setStatus(request.status() == null ? user.getStatus() : request.status());
        if (request.password() != null && !request.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        userMapper.update(user);
        jdbcTemplate.update("UPDATE sys_user SET dept_id = ? WHERE id = ?", request.deptId(), userId);
        var memberId = jdbcTemplate.queryForObject(
                "SELECT id FROM sys_tenant_member WHERE tenant_id = ? AND user_id = ?",
                UUID.class, DEMO_TENANT_ID, userId);
        assignRoles(memberId, request.roleIds());
    }

    @Transactional
    public void deleteUser(UUID userId) {
        jdbcTemplate.update("DELETE FROM sys_member_role WHERE tenant_member_id IN (SELECT id FROM sys_tenant_member WHERE user_id = ?)", userId);
        jdbcTemplate.update("DELETE FROM sys_tenant_member WHERE user_id = ?", userId);
        userMapper.deleteById(userId);
    }

    public List<Map<String, Object>> listRoles() {
        return queryMapper.selectRoles(DEMO_TENANT_ID).stream().<Map<String, Object>>map(row -> {
            var copy = new HashMap<String, Object>(row);
            copy.put("permissionCodes", queryMapper.selectPermissionCodesByRoleId((UUID) row.get("id")));
            return copy;
        }).toList();
    }

    public List<String> listPermissionOptions() {
        return jdbcTemplate.queryForList("SELECT code FROM sys_permission ORDER BY code", String.class);
    }

    @Transactional
    public UUID createRole(RoleSaveRequest request) {
        var roleId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO sys_role(id, tenant_id, code, name, built_in) VALUES (?, ?, ?, ?, FALSE)",
                roleId, DEMO_TENANT_ID, request.code(), request.name());
        saveRolePermissions(roleId, request.permissionCodes());
        return roleId;
    }

    @Transactional
    public void updateRole(UUID roleId, RoleSaveRequest request) {
        jdbcTemplate.update("UPDATE sys_role SET code = ?, name = ? WHERE id = ?", request.code(), request.name(), roleId);
        saveRolePermissions(roleId, request.permissionCodes());
    }

    @Transactional
    public void deleteRole(UUID roleId) {
        jdbcTemplate.update("DELETE FROM sys_role WHERE id = ? AND built_in = FALSE", roleId);
    }

    public List<NavigationItem> listMenus() {
        var flat = navigationMapper.selectListByQuery(QueryWrapper.create().orderBy("sort", true).orderBy("name", true))
                .stream()
                .map(row -> NavigationItem.builder()
                        .id(row.getId())
                        .parentId(row.getParentId())
                        .name(row.getName())
                        .path(row.getPath())
                        .icon(row.getIcon())
                        .permission(row.getPermission())
                        .type(row.getType())
                        .sort(row.getSort())
                        .visible(row.isVisible())
                        .source("PLATFORM")
                        .build())
                .toList();
        return NavigationTreeBuilder.buildTree(flat);
    }

    public void saveMenu(MenuSaveRequest request) {
        var row = new SysNavigation();
        row.setId(request.id());
        row.setParentId(request.parentId());
        row.setName(request.name());
        row.setPath(request.path());
        row.setIcon(request.icon());
        row.setPermission(request.permission());
        row.setType(request.type() == null ? "ROUTE" : request.type());
        row.setSort(request.sort());
        row.setVisible(request.visible());
        if (navigationMapper.selectOneById(request.id()) == null) {
            navigationMapper.insert(row);
        } else {
            navigationMapper.update(row);
        }
    }

    public void deleteMenu(String id) {
        navigationMapper.deleteById(id);
    }

    public List<SysDept> listDepts() {
        return deptMapper.selectAll();
    }

    public UUID createDept(DeptSaveRequest request) {
        var dept = new SysDept();
        dept.setId(UUID.randomUUID());
        dept.setParentId(request.parentId());
        dept.setName(request.name());
        dept.setSort(request.sort());
        dept.setStatus(request.status() == null ? "ACTIVE" : request.status());
        deptMapper.insert(dept);
        return dept.getId();
    }

    public void updateDept(UUID id, DeptSaveRequest request) {
        var dept = deptMapper.selectOneById(id);
        if (dept == null) {
            throw new IllegalArgumentException("部门不存在");
        }
        dept.setParentId(request.parentId());
        dept.setName(request.name());
        dept.setSort(request.sort());
        dept.setStatus(request.status() == null ? dept.getStatus() : request.status());
        deptMapper.update(dept);
    }

    public void deleteDept(UUID id) {
        deptMapper.deleteById(id);
    }

    private void assignRoles(UUID memberId, List<UUID> roleIds) {
        jdbcTemplate.update("DELETE FROM sys_member_role WHERE tenant_member_id = ?", memberId);
        if (roleIds == null) {
            return;
        }
        for (var roleId : roleIds) {
            jdbcTemplate.update("INSERT INTO sys_member_role(tenant_member_id, role_id) VALUES (?, ?)", memberId, roleId);
        }
    }

    private void saveRolePermissions(UUID roleId, List<String> permissionCodes) {
        jdbcTemplate.update("DELETE FROM sys_role_permission WHERE role_id = ?", roleId);
        for (var code : permissionCodes) {
            jdbcTemplate.update("""
                    INSERT INTO sys_role_permission(role_id, permission_id)
                    SELECT ?, id FROM sys_permission WHERE code = ?
                    """, roleId, code);
        }
    }
}
