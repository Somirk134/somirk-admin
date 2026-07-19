package com.somirk.platform.core.identity.mapper;

import com.mybatisflex.core.BaseMapper;
import com.somirk.platform.core.identity.entity.SysTenant;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.UUID;

@Mapper
public interface SysTenantMapper extends BaseMapper<SysTenant> {
    @Select("""
            SELECT t.*
            FROM sys_tenant t
            JOIN sys_tenant_member tm ON tm.tenant_id = t.id
            WHERE tm.user_id = #{userId}
              AND tm.status = 'ACTIVE'
              AND t.status = 'ACTIVE'
            ORDER BY t.name
            """)
    List<SysTenant> selectActiveTenantsByUserId(@Param("userId") UUID userId);
}
