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
            SELECT u.id, u.username, u.display_name AS displayName, u.email, u.phone, u.gender,
                   u.status, u.is_quit AS isQuit, u.dept_id AS deptId,
                   COALESCE(d.name, '') AS deptName, u.created_at AS createdAt
            FROM sys_user u
            LEFT JOIN sys_dept d ON d.id = u.dept_id
            ORDER BY u.created_at DESC
            """)
    List<Map<String, Object>> selectUsers();

    @Select("""
            SELECT ur.role_id
            FROM sys_user_role ur
            WHERE ur.user_id = #{userId}
            """)
    List<String> selectRoleIdsByUserId(@Param("userId") UUID userId);

    @Select("""
            SELECT r.id, r.code, r.name, r.built_in AS builtIn, r.data_scope AS dataScope,
                   r.sort, r.status, r.remark, r.created_at AS createdAt,
                   COUNT(DISTINCT ur.user_id) AS memberCount
            FROM sys_role r
            LEFT JOIN sys_user_role ur ON ur.role_id = r.id
            GROUP BY r.id, r.code, r.name, r.built_in, r.data_scope, r.sort, r.status, r.remark, r.created_at
            ORDER BY r.sort, r.created_at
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
