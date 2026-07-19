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
            FROM sys_tenant_member tm
            JOIN sys_member_role mr ON mr.tenant_member_id = tm.id
            JOIN sys_role r ON r.id = mr.role_id AND r.tenant_id = tm.tenant_id
            JOIN sys_role_permission rp ON rp.role_id = r.id
            JOIN sys_permission p ON p.id = rp.permission_id
            WHERE tm.user_id = #{userId}
              AND tm.tenant_id = #{tenantId}
              AND tm.status = 'ACTIVE'
            ORDER BY p.code
            """)
    List<PermissionRow> findGrantsByUserAndTenant(@Param("userId") UUID userId, @Param("tenantId") UUID tenantId);

    record PermissionRow(String code, String type) {
    }
}
