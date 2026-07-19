package com.somirk.platform.core.authorization.mapper;

import com.somirk.platform.core.authorization.repository.PermissionRepository;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.UUID;

@Mapper
public interface PermissionMapper {
    @Select("""
            SELECT DISTINCT p.code AS code, p.type AS type
            FROM sys_user_role ur
            JOIN sys_role_permission rp ON rp.role_id = ur.role_id
            JOIN sys_permission p ON p.id = rp.permission_id
            WHERE ur.user_id = #{userId}
            ORDER BY p.code
            """)
    List<PermissionRow> findGrantsByUser(@Param("userId") UUID userId);

    record PermissionRow(String code, String type) {
    }
}
