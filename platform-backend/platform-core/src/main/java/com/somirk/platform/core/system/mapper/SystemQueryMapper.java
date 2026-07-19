package com.somirk.platform.core.system.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mapper
public interface SystemQueryMapper {
    @Select("""
            SELECT u.id, u.username, u.display_name AS displayName, u.email, u.status, u.dept_id AS deptId,
                   COALESCE(d.name, '') AS deptName
            FROM sys_user u
            LEFT JOIN sys_dept d ON d.id = u.dept_id
            ORDER BY u.created_at DESC
            """)
    List<Map<String, Object>> selectUsers();

    @Select("""
            SELECT ur.role_id AS roleId
            FROM sys_user_role ur
            WHERE ur.user_id = #{userId}
            """)
    List<UUID> selectRoleIdsByUserId(@Param("userId") UUID userId);

    @Select("""
            SELECT r.id, r.code, r.name, r.built_in AS builtIn,
                   COUNT(DISTINCT ur.user_id) AS memberCount
            FROM sys_role r
            LEFT JOIN sys_user_role ur ON ur.role_id = r.id
            GROUP BY r.id, r.code, r.name, r.built_in
            ORDER BY r.created_at
            """)
    List<Map<String, Object>> selectRoles();

    @Select("""
            SELECT p.code
            FROM sys_permission p
            JOIN sys_role_permission rp ON rp.permission_id = p.id
            WHERE rp.role_id = #{roleId}
            ORDER BY p.code
            """)
    List<String> selectPermissionCodesByRoleId(@Param("roleId") UUID roleId);
}
