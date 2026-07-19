package com.somirk.platform.core.navigation.mapper;

import com.mybatisflex.core.BaseMapper;
import com.somirk.platform.core.navigation.entity.SysNavigation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysNavigationMapper extends BaseMapper<SysNavigation> {
    @Select("""
            SELECT id, parent_id, name, path, icon, permission, type, sort, visible, created_at
            FROM sys_navigation
            WHERE visible = TRUE
            ORDER BY sort, name
            """)
    List<SysNavigation> selectVisible();
}
