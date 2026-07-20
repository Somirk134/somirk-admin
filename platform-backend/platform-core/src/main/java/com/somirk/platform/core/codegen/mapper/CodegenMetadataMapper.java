package com.somirk.platform.core.codegen.mapper;

import com.somirk.platform.core.codegen.model.ColumnMetadata;
import com.somirk.platform.core.codegen.model.DatabaseTableView;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CodegenMetadataMapper {
    @Select("""
            SELECT TABLE_NAME AS tableName,
                   COALESCE(TABLE_COMMENT, '') AS tableComment,
                   DATE_FORMAT(CREATE_TIME, '%Y-%m-%d %H:%i:%s') AS createTime
            FROM information_schema.TABLES
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_TYPE = 'BASE TABLE'
            ORDER BY TABLE_NAME
            """)
    List<DatabaseTableView> selectDatabaseTables();

    @Select("""
            SELECT COLUMN_NAME AS columnName,
                   COALESCE(COLUMN_COMMENT, '') AS columnComment,
                   COLUMN_TYPE AS columnType,
                   COLUMN_KEY AS columnKey
            FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = #{tableName}
            ORDER BY ORDINAL_POSITION
            """)
    List<ColumnMetadata> selectTableColumns(@Param("tableName") String tableName);
}
