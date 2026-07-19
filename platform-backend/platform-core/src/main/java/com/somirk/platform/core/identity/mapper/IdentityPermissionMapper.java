package com.somirk.platform.core.identity.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.UUID;

@Mapper
public interface IdentityPermissionMapper {
    @Select("""
            SELECT COUNT(1)
            FROM sys_tenant_member
            WHERE user_id = #{userId}
              AND tenant_id = #{tenantId}
              AND status = 'ACTIVE'
            """)
    int countActiveMembership(@Param("userId") UUID userId, @Param("tenantId") UUID tenantId);
}
