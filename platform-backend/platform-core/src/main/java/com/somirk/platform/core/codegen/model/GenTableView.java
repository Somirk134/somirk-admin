package com.somirk.platform.core.codegen.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record GenTableView(
        String id,
        @NotBlank(message = "表名不能为空")
        @Size(max = 128, message = "表名长度不能超过128")
        String tableName,
        String tableComment,
        @NotBlank(message = "类名不能为空")
        @Size(max = 128, message = "类名长度不能超过128")
        String className,
        @NotBlank(message = "模块名不能为空")
        @Size(max = 64, message = "模块名长度不能超过64")
        String moduleName,
        @NotBlank(message = "业务名不能为空")
        @Size(max = 64, message = "业务名长度不能超过64")
        String businessName,
        @NotBlank(message = "功能名不能为空")
        @Size(max = 128, message = "功能名长度不能超过128")
        String functionName,
        @NotBlank(message = "包名不能为空")
        @Size(max = 256, message = "包名长度不能超过256")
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
        List<GenColumnView> columns) {
}
