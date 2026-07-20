package com.somirk.platform.core.codegen.support;

import com.somirk.platform.core.codegen.model.ColumnMetadata;
import com.somirk.platform.core.codegen.model.GenColumnView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class CodegenImportSupport {
    private static final Set<String> AUDIT_FIELDS = Set.of(
            "id", "created_at", "updated_at", "create_time", "update_time", "create_by", "update_by", "deleted"
    );

    private CodegenImportSupport() {
    }

    public static String tableNameToClassName(String tableName) {
        var name = tableName.replaceFirst("^(sys_|biz_)", "");
        var sb = new StringBuilder();
        boolean upper = false;
        for (char c : name.toCharArray()) {
            if (c == '_') {
                upper = true;
                continue;
            }
            sb.append(upper ? Character.toUpperCase(c) : c);
            upper = false;
        }
        if (!sb.isEmpty()) {
            sb.setCharAt(0, Character.toUpperCase(sb.charAt(0)));
        }
        return sb.toString();
    }

    public static String tableNameToBusinessName(String tableName) {
        return tableName.replaceFirst("^(sys_|biz_)", "").replace("_", "");
    }

    public static String columnNameToJavaField(String columnName) {
        var sb = new StringBuilder();
        boolean upper = false;
        for (char c : columnName.toCharArray()) {
            if (c == '_') {
                upper = true;
                continue;
            }
            sb.append(upper ? Character.toUpperCase(c) : c);
            upper = false;
        }
        return sb.toString();
    }

    public static String inferJavaType(String columnType) {
        var type = columnType.toLowerCase(Locale.ROOT);
        if (type.contains("uuid")) return "UUID";
        if (type.contains("bigint")) return "Long";
        if (type.contains("int")) return "Integer";
        if (type.contains("bool")) return "Boolean";
        if (type.contains("decimal") || type.contains("numeric")) return "BigDecimal";
        if (type.contains("timestamp") || type.contains("datetime") || type.contains("date")) return "Instant";
        return "String";
    }

    public static String inferHtmlType(String columnName, String columnType, String javaType) {
        var name = columnName.toLowerCase(Locale.ROOT);
        var type = columnType.toLowerCase(Locale.ROOT);
        if (name.contains("status") || name.endsWith("_type") || "type".equals(name) || name.contains("sex")) {
            return "select";
        }
        if (type.contains("text") || name.contains("content") || name.contains("description")) {
            return "textarea";
        }
        if (type.contains("timestamp") || type.contains("datetime") || type.contains("date")) {
            return "datetime";
        }
        if (name.startsWith("is_") || type.contains("bool")) {
            return "switch";
        }
        if (name.contains("avatar") || name.contains("image") || name.contains("cover")) {
            return "imageUpload";
        }
        if (name.contains("file") || name.contains("attachment")) {
            return "fileUpload";
        }
        return "input";
    }

    public static GenColumnView buildDefaultColumn(String columnName, String columnComment, String columnType, int sort) {
        var javaField = columnNameToJavaField(columnName);
        var isPk = "id".equals(columnName) ? 1 : 0;
        var isAudit = AUDIT_FIELDS.contains(columnName);
        var javaType = inferJavaType(columnType);
        var isRequired = (isPk == 1 || List.of("name", "title", "code", "username").stream().anyMatch(columnName::contains)) ? 1 : 0;
        var isQuery = List.of("name", "title", "code", "status", "username").stream().anyMatch(columnName::contains) ? 1 : 0;
        var queryType = columnName.contains("name") || columnName.contains("title") ? "LIKE" : "EQ";
        var dictType = columnName.contains("status") ? "sys_user_status" : null;
        return new GenColumnView(
                null,
                columnName,
                columnComment == null || columnComment.isBlank() ? columnName : columnComment,
                columnType,
                javaType,
                javaField,
                isPk,
                isPk,
                isRequired,
                isAudit ? 0 : 1,
                (isAudit || isPk == 1) ? 0 : 1,
                (isAudit && isPk == 0) ? 0 : 1,
                isQuery,
                queryType,
                inferHtmlType(columnName, columnType, javaType),
                dictType,
                sort
        );
    }

    public static Map<String, Object> buildImportDefaults(
            String tableName,
            String tableComment,
            List<ColumnMetadata> columns,
            String author
    ) {
        var className = tableNameToClassName(tableName);
        var businessName = tableNameToBusinessName(tableName);
        var moduleName = tableName.startsWith("biz_") ? "biz" : "system";
        var columnViews = new ArrayList<GenColumnView>();
        for (int i = 0; i < columns.size(); i++) {
            var col = columns.get(i);
            columnViews.add(buildDefaultColumn(col.columnName(), col.columnComment(), col.columnType(), i + 1));
        }
        var defaults = new java.util.LinkedHashMap<String, Object>();
        defaults.put("tableName", tableName);
        defaults.put("tableComment", tableComment == null ? "" : tableComment);
        defaults.put("className", className);
        defaults.put("moduleName", moduleName);
        defaults.put("businessName", businessName);
        defaults.put("functionName", tableComment == null || tableComment.isBlank() ? className : tableComment);
        defaults.put("packageName", "com.somirk.platform.core." + moduleName);
        defaults.put("author", author == null || author.isBlank() ? "Somirk" : author);
        defaults.put("preset", "fullstack");
        defaults.put("formLayout", "grid");
        defaults.put("genType", "crud");
        defaults.put("parentMenuId", "system".equals(moduleName) ? "nav-system" : "nav-dev");
        defaults.put("genPath", "/");
        defaults.put("remark", "");
        defaults.put("columns", columnViews);
        return defaults;
    }
}
