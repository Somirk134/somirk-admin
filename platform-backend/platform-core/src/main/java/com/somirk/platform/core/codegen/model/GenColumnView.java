package com.somirk.platform.core.codegen.model;

public record GenColumnView(
        String id,
        String columnName,
        String columnComment,
        String columnType,
        String javaType,
        String javaField,
        int isPk,
        int isIncrement,
        int isRequired,
        int isInsert,
        int isEdit,
        int isList,
        int isQuery,
        String queryType,
        String htmlType,
        String dictType,
        int sort
) {
}
