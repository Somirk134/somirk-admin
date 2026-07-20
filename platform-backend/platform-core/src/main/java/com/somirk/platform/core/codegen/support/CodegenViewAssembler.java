package com.somirk.platform.core.codegen.support;

import com.somirk.platform.core.codegen.entity.GenColumnEntity;
import com.somirk.platform.core.codegen.entity.GenTableEntity;
import com.somirk.platform.core.codegen.model.GenColumnView;
import com.somirk.platform.core.codegen.model.GenTableView;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

public final class CodegenViewAssembler {
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private CodegenViewAssembler() {
    }

    public static GenTableView toView(GenTableEntity table, List<GenColumnEntity> columns) {
        return new GenTableView(
                table.getId().toString(),
                table.getTableName(),
                table.getTableComment(),
                table.getClassName(),
                table.getModuleName(),
                table.getBusinessName(),
                table.getFunctionName(),
                table.getPackageName(),
                table.getAuthor(),
                table.getPreset(),
                table.getFormLayout(),
                table.getGenType(),
                table.getParentMenuId(),
                table.getGenPath(),
                table.getRemark(),
                formatTime(table.getCreatedAt()),
                formatTime(table.getUpdatedAt()),
                columns.stream().map(CodegenViewAssembler::toColumnView).toList()
        );
    }

    public static GenColumnView toColumnView(GenColumnEntity column) {
        return new GenColumnView(
                column.getId().toString(),
                column.getColumnName(),
                column.getColumnComment(),
                column.getColumnType(),
                column.getJavaType(),
                column.getJavaField(),
                column.getIsPk(),
                column.getIsIncrement(),
                column.getIsRequired(),
                column.getIsInsert(),
                column.getIsEdit(),
                column.getIsList(),
                column.getIsQuery(),
                column.getQueryType(),
                column.getHtmlType(),
                column.getDictType(),
                column.getSort()
        );
    }

    public static GenColumnEntity toColumnEntity(UUID tableId, GenColumnView view) {
        var entity = new GenColumnEntity();
        entity.setId(view.id() == null ? UUID.randomUUID() : UUID.fromString(view.id()));
        entity.setTableId(tableId);
        entity.setColumnName(view.columnName());
        entity.setColumnComment(view.columnComment());
        entity.setColumnType(view.columnType());
        entity.setJavaType(view.javaType());
        entity.setJavaField(view.javaField());
        entity.setIsPk(view.isPk());
        entity.setIsIncrement(view.isIncrement());
        entity.setIsRequired(view.isRequired());
        entity.setIsInsert(view.isInsert());
        entity.setIsEdit(view.isEdit());
        entity.setIsList(view.isList());
        entity.setIsQuery(view.isQuery());
        entity.setQueryType(view.queryType());
        entity.setHtmlType(view.htmlType());
        entity.setDictType(view.dictType());
        entity.setSort(view.sort());
        return entity;
    }

    private static String formatTime(Instant instant) {
        return instant == null ? null : TIME_FORMATTER.format(instant);
    }
}
