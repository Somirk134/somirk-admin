package com.somirk.platform.core.system.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.navigation.entity.SysNavigation;
import com.somirk.platform.core.navigation.mapper.SysNavigationMapper;
import com.somirk.platform.core.navigation.model.NavigationItem;
import com.somirk.platform.core.navigation.support.NavigationTreeBuilder;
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

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SystemAdminService {
    private static final String DEFAULT_PASSWORD = "Somirk@2026";
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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
        return queryMapper.selectUsers().stream().map(row -> {
            var userId = asUuid(get(row, "id"));
            var map = new LinkedHashMap<String, Object>();
            map.put("id", userId.toString());
            map.put("username", asString(get(row, "username")));
            map.put("displayName", asString(get(row, "displayName")));
            map.put("email", asString(get(row, "email")));
            map.put("phone", nullableString(get(row, "phone")));
            map.put("gender", asInt(get(row, "gender"), 0));
            map.put("status", asString(get(row, "status")));
            map.put("isQuit", toBoolean(get(row, "isQuit")));
            var deptId = get(row, "deptId");
            map.put("deptId", deptId == null ? null : asUuid(deptId).toString());
            map.put("deptName", asString(get(row, "deptName")));
            map.put("roleIds", queryMapper.selectRoleIdsByUserId(userId.toString()));
            map.put("createdAt", formatDateTime(get(row, "createdAt")));
            return (Map<String, Object>) map;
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
                request.password() == null || request.password().isBlank() ? DEFAULT_PASSWORD : request.password()));
        user.setDisplayName(request.displayName());
        user.setEmail(request.email());
        user.setPhone(request.phone());
        user.setGender(request.gender() == null ? 0 : request.gender());
        user.setStatus(request.status() == null ? "ACTIVE" : request.status());
        user.setQuit(false);
        userMapper.insert(user);
        jdbcTemplate.update(
                "UPDATE sys_user SET dept_id = ? WHERE id = ?",
                asJdbcId(request.deptId()),
                asJdbcId(userId));
        assignRoles(userId, request.roleIds());
        return userId;
    }

    @Transactional
    public void updateUser(UUID userId, UserSaveRequest request) {
        var user = requireUser(userId);
        user.setDisplayName(request.displayName());
        user.setEmail(request.email());
        user.setPhone(request.phone());
        if (request.gender() != null) {
            user.setGender(request.gender());
        }
        if (request.status() != null && !"PENDING".equals(user.getStatus()) && !"REJECTED".equals(user.getStatus())) {
            user.setStatus(request.status());
        }
        if (request.password() != null && !request.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        userMapper.update(user);
        jdbcTemplate.update(
                "UPDATE sys_user SET dept_id = ? WHERE id = ?",
                asJdbcId(request.deptId()),
                asJdbcId(userId));
        assignRoles(userId, request.roleIds());
    }

    @Transactional
    public void deleteUser(UUID userId) {
        var user = requireUser(userId);
        if ("admin".equals(user.getUsername())) {
            throw new IllegalArgumentException("不能删除超级管理员账号");
        }
        jdbcTemplate.update("DELETE FROM sys_user_role WHERE user_id = ?", asJdbcId(userId));
        userMapper.deleteById(userId);
    }

    @Transactional
    public void approveUser(UUID userId) {
        var user = requireUser(userId);
        if (!"PENDING".equals(user.getStatus())) {
            throw new IllegalArgumentException("仅待审核用户可通过审核");
        }
        user.setStatus("ACTIVE");
        userMapper.update(user);
    }

    @Transactional
    public void rejectUser(UUID userId) {
        var user = requireUser(userId);
        if (!"PENDING".equals(user.getStatus())) {
            throw new IllegalArgumentException("仅待审核用户可拒绝审核");
        }
        user.setStatus("REJECTED");
        userMapper.update(user);
    }

    @Transactional
    public void resetUserPassword(UUID userId) {
        var user = requireUser(userId);
        if ("PENDING".equals(user.getStatus())) {
            throw new IllegalArgumentException("待审核用户不能重置密码");
        }
        user.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
        userMapper.update(user);
    }

    @Transactional
    public void toggleUserQuit(UUID userId) {
        var user = requireUser(userId);
        user.setQuit(!Boolean.TRUE.equals(user.getQuit()));
        userMapper.update(user);
    }

    public List<Map<String, Object>> listRoles() {
        return queryMapper.selectRoles().stream().map(row -> {
            var roleId = asUuid(get(row, "id"));
            var map = new LinkedHashMap<String, Object>();
            map.put("id", roleId.toString());
            map.put("code", asString(get(row, "code")));
            map.put("name", asString(get(row, "name")));
            map.put("builtIn", toBoolean(get(row, "builtIn")));
            map.put("memberCount", asInt(get(row, "memberCount"), 0));
            map.put("permissionCodes", queryMapper.selectPermissionCodesByRoleId(roleId.toString()));
            map.put("dataScope", asString(get(row, "dataScope"), "ALL"));
            map.put("sort", asInt(get(row, "sort"), 0));
            map.put("status", asString(get(row, "status"), "ACTIVE"));
            map.put("remark", nullableString(get(row, "remark")));
            map.put("createdAt", formatDateTime(get(row, "createdAt")));
            return (Map<String, Object>) map;
        }).toList();
    }

    public List<String> listPermissionOptions() {
        return jdbcTemplate.queryForList("SELECT code FROM sys_permission ORDER BY code", String.class);
    }

    @Transactional
    public UUID createRole(RoleSaveRequest request) {
        var roleId = UUID.randomUUID();
        jdbcTemplate.update(
                """
                        INSERT INTO sys_role(id, code, name, built_in, data_scope, sort, status, remark)
                        VALUES (?, ?, ?, FALSE, ?, ?, ?, ?)
                        """,
                asJdbcId(roleId),
                request.code(),
                request.name(),
                request.dataScope() == null || request.dataScope().isBlank() ? "ALL" : request.dataScope(),
                request.sort() == null ? 0 : request.sort(),
                request.status() == null || request.status().isBlank() ? "ACTIVE" : request.status(),
                request.remark());
        saveRolePermissions(roleId, request.permissionCodes());
        return roleId;
    }

    @Transactional
    public void updateRole(UUID roleId, RoleSaveRequest request) {
        jdbcTemplate.update(
                """
                        UPDATE sys_role
                        SET code = ?, name = ?, data_scope = ?, sort = ?, status = ?, remark = ?
                        WHERE id = ?
                        """,
                request.code(),
                request.name(),
                request.dataScope() == null || request.dataScope().isBlank() ? "ALL" : request.dataScope(),
                request.sort() == null ? 0 : request.sort(),
                request.status() == null || request.status().isBlank() ? "ACTIVE" : request.status(),
                request.remark(),
                asJdbcId(roleId));
        saveRolePermissions(roleId, request.permissionCodes());
    }

    @Transactional
    public void deleteRole(UUID roleId) {
        Integer builtIn = jdbcTemplate.queryForObject(
                "SELECT built_in FROM sys_role WHERE id = ?", Integer.class, asJdbcId(roleId));
        if (builtIn == null) {
            throw new IllegalArgumentException("角色不存在");
        }
        if (builtIn != 0) {
            throw new IllegalArgumentException("内置角色不能删除");
        }
        jdbcTemplate.update("DELETE FROM sys_role_permission WHERE role_id = ?", asJdbcId(roleId));
        jdbcTemplate.update("DELETE FROM sys_user_role WHERE role_id = ?", asJdbcId(roleId));
        int deleted = jdbcTemplate.update("DELETE FROM sys_role WHERE id = ? AND built_in = 0", asJdbcId(roleId));
        if (deleted == 0) {
            throw new IllegalArgumentException("角色删除失败");
        }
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

    private SysUser requireUser(UUID userId) {
        var user = userMapper.selectOneById(userId);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }
        return user;
    }

    private void assignRoles(UUID userId, List<UUID> roleIds) {
        jdbcTemplate.update("DELETE FROM sys_user_role WHERE user_id = ?", asJdbcId(userId));
        if (roleIds == null) {
            return;
        }
        for (var roleId : roleIds) {
            jdbcTemplate.update(
                    "INSERT INTO sys_user_role(user_id, role_id) VALUES (?, ?)",
                    asJdbcId(userId),
                    asJdbcId(roleId));
        }
    }

    private void saveRolePermissions(UUID roleId, List<String> permissionCodes) {
        jdbcTemplate.update("DELETE FROM sys_role_permission WHERE role_id = ?", asJdbcId(roleId));
        if (permissionCodes == null) {
            return;
        }
        for (var code : permissionCodes) {
            if (code == null || code.isBlank()) {
                continue;
            }
            jdbcTemplate.update("""
                    INSERT INTO sys_role_permission(role_id, permission_id)
                    SELECT ?, id FROM sys_permission WHERE code = ?
                    """, asJdbcId(roleId), code);
        }
    }

    /** MySQL CHAR(36) 需要字符串；直接传 UUID 会被当成 Java 序列化二进制写入。 */
    private static String asJdbcId(UUID id) {
        return id == null ? null : id.toString();
    }

    private Object get(Map<String, Object> row, String key) {
        if (row.containsKey(key)) {
            return row.get(key);
        }
        for (var entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private UUID asUuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value == null) {
            throw new IllegalArgumentException("缺少 id");
        }
        return UUID.fromString(value.toString());
    }

    private String asString(Object value) {
        return asString(value, "");
    }

    private String asString(Object value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        return value.toString();
    }

    private String nullableString(Object value) {
        return value == null ? null : value.toString();
    }

    private int asInt(Object value, int defaultValue) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null) {
            return defaultValue;
        }
        return Integer.parseInt(value.toString());
    }

    private boolean toBoolean(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof Number number) {
            return number.intValue() != 0;
        }
        if (value instanceof String text) {
            return "true".equalsIgnoreCase(text) || "1".equals(text);
        }
        return false;
    }

    private String formatDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Instant instant) {
            return DATE_TIME.withZone(ZONE).format(instant);
        }
        if (value instanceof LocalDateTime localDateTime) {
            return DATE_TIME.format(localDateTime);
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return DATE_TIME.format(timestamp.toLocalDateTime());
        }
        if (value instanceof java.util.Date date) {
            return DATE_TIME.withZone(ZONE).format(date.toInstant());
        }
        var text = value.toString().trim();
        if (text.length() >= 19) {
            return text.substring(0, 19).replace('T', ' ');
        }
        return text;
    }
}
