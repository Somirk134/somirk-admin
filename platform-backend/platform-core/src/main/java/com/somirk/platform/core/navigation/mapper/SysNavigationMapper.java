package com.somirk.platform.core.navigation.mapper;

import com.mybatisflex.core.BaseMapper;
import com.somirk.platform.core.navigation.entity.SysNavigation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.UUID;

@Mapper
public interface SysNavigationMapper extends BaseMapper<SysNavigation> {
    @Select("""
            SELECT id, parent_id, name, path, icon, permission, type, sort, visible, tenant_id, created_at
            FROM sys_navigation
            WHERE visible = TRUE
              AND (tenant_id IS NULL OR tenant_id = #{tenantId})
            ORDER BY sort, name
            """)
    List<SysNavigation> selectVisibleByTenant(@Param("tenantId") UUID tenantId);
}
