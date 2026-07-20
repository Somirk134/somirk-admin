package com.somirk.platform.core.navigation.mapper;

import com.mybatisflex.core.BaseMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.navigation.entity.SysNavigation;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysNavigationMapper extends BaseMapper<SysNavigation> {
    default List<SysNavigation> selectVisible() {
        return selectListByQuery(QueryWrapper.create()
                .where("visible = ?", 1)
                .orderBy("sort", true)
                .orderBy("name", true));
    }
}
