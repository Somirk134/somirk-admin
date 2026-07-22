package com.somirk.platform.core.system.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.mapper.SysUserMapper;
import com.somirk.platform.core.navigation.mapper.SysNavigationMapper;
import com.somirk.platform.core.system.entity.SysDept;
import com.somirk.platform.core.system.mapper.SysDeptMapper;
import com.somirk.platform.core.system.mapper.SystemQueryMapper;
import com.somirk.platform.core.system.model.DeptSaveRequest;
import com.somirk.platform.core.system.model.UserSaveRequest;
import com.somirk.platform.shared.api.BusinessException;
import com.somirk.platform.shared.api.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SystemAdminServiceTest {
    @Mock
    private SystemQueryMapper queryMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private SysDeptMapper deptMapper;
    @Mock
    private SysNavigationMapper navigationMapper;
    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private SystemAdminService service;

    @Test
    void createUser_rejectsDuplicateUsername() {
        var existing = new SysUser();
        existing.setUsername("alice");
        when(userMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(existing);

        var request = new UserSaveRequest(
                "alice", null, "Alice", "alice@example.com", null, 0, "ACTIVE", null, List.of());

        var ex = assertThrows(BusinessException.class, () -> service.createUser(request));
        assertEquals(ErrorCode.CONFLICT, ex.errorCode());
        assertEquals("用户名已存在", ex.getMessage());
        verify(userMapper, never()).insert(any());
    }

    @Test
    void createUser_insertsWithDefaultPassword() {
        when(userMapper.selectOneByQuery(any(QueryWrapper.class))).thenReturn(null);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");

        var request = new UserSaveRequest(
                "bob", null, "Bob", "bob@example.com", null, 0, "ACTIVE", null, List.of());

        var userId = service.createUser(request);

        assertNotNull(userId);
        verify(passwordEncoder).encode("Somirk@2026");
        verify(userMapper).insert(any(SysUser.class));
    }

    @Test
    void deleteUser_rejectsAdminAccount() {
        var userId = UUID.randomUUID();
        var user = new SysUser();
        user.setId(userId);
        user.setUsername("admin");
        when(userMapper.selectOneById(userId)).thenReturn(user);

        var ex = assertThrows(BusinessException.class, () -> service.deleteUser(userId));
        assertEquals(ErrorCode.CONFLICT, ex.errorCode());
        assertEquals("不能删除超级管理员账号", ex.getMessage());
        verify(userMapper, never()).deleteById(userId);
    }

    @Test
    void deleteUser_throwsWhenMissing() {
        var userId = UUID.randomUUID();
        when(userMapper.selectOneById(userId)).thenReturn(null);

        var ex = assertThrows(BusinessException.class, () -> service.deleteUser(userId));
        assertEquals(ErrorCode.NOT_FOUND, ex.errorCode());
        assertEquals("用户不存在", ex.getMessage());
    }

    @Test
    void approveUser_requiresPendingStatus() {
        var userId = UUID.randomUUID();
        var user = new SysUser();
        user.setId(userId);
        user.setStatus("ACTIVE");
        when(userMapper.selectOneById(userId)).thenReturn(user);

        var ex = assertThrows(BusinessException.class, () -> service.approveUser(userId));
        assertEquals(ErrorCode.CONFLICT, ex.errorCode());
        assertEquals("仅待审核用户可通过审核", ex.getMessage());
    }

    @Test
    void deleteRole_rejectsBuiltInRole() {
        var roleId = UUID.randomUUID();
        when(jdbcTemplate.queryForObject(
                eq("SELECT built_in FROM sys_role WHERE id = ?"), eq(Integer.class), eq(roleId.toString())))
                .thenReturn(1);

        var ex = assertThrows(BusinessException.class, () -> service.deleteRole(roleId));
        assertEquals(ErrorCode.CONFLICT, ex.errorCode());
        assertEquals("内置角色不能删除", ex.getMessage());
    }

    @Test
    void updateDept_throwsWhenMissing() {
        var deptId = UUID.randomUUID();
        when(deptMapper.selectOneById(deptId)).thenReturn(null);

        var request = new DeptSaveRequest(null, "研发部", 1, "ACTIVE");
        var ex = assertThrows(BusinessException.class, () -> service.updateDept(deptId, request));
        assertEquals(ErrorCode.NOT_FOUND, ex.errorCode());
        assertEquals("部门不存在", ex.getMessage());
    }

    @Test
    void updateDept_updatesExistingDept() {
        var deptId = UUID.randomUUID();
        var dept = new SysDept();
        dept.setId(deptId);
        dept.setName("旧名称");
        dept.setStatus("ACTIVE");
        when(deptMapper.selectOneById(deptId)).thenReturn(dept);

        var request = new DeptSaveRequest(null, "新名称", 2, "INACTIVE");
        service.updateDept(deptId, request);

        assertEquals("新名称", dept.getName());
        assertEquals(2, dept.getSort());
        assertEquals("INACTIVE", dept.getStatus());
        verify(deptMapper).update(dept);
    }
}
