package com.somirk.platform.core.codegen.mapper;

import com.mybatisflex.core.BaseMapper;
import com.somirk.platform.core.codegen.entity.GenTableEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GenTableMapper extends BaseMapper<GenTableEntity> {
}
