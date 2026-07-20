package com.somirk.platform.core.codegen.model;

import java.util.List;

public record GenTableView(
        String id,
        String tableName,
        String tableComment,
        String className,
        String moduleName,
        String businessName,
        String functionName,
        String packageName,
        String author,
        String preset,
        String formLayout,
        String genType,
        String parentMenuId,
        String genPath,
        String remark,
        String createTime,
        String updateTime,
        List<GenColumnView> columns
) {
}
