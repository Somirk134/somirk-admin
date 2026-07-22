package com.somirk.platform.core.codegen.service;

import com.somirk.platform.core.codegen.model.CodegenFileView;
import com.somirk.platform.core.codegen.model.GenColumnView;
import com.somirk.platform.core.codegen.model.GenTableView;
import com.somirk.platform.core.codegen.model.ScaffoldChecklistItem;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CodegenTemplateService {
    public List<CodegenFileView> generateCodegenFiles(GenTableView table) {
        var preset = table.preset() == null ? "fullstack" : table.preset();
        var files = new ArrayList<CodegenFileView>();
        var includeBackend = "fullstack".equals(preset) || "backend".equals(preset);
        var includeFrontend = "fullstack".equals(preset) || "frontend".equals(preset);
        var includeApiOnly = "api-only".equals(preset);

        if (includeBackend) {
            files.add(generateEntity(table));
            files.add(generateMapper(table));
            files.add(generateService(table));
            files.add(generateController(table));
            files.add(generateCreateTableSql(table));
        }
        if (includeFrontend) {
            files.add(generateApiTs(table));
            files.add(generateVuePage(table));
        }
        if (includeApiOnly) {
            files.add(generateApiTs(table));
        }
        files.add(generateMenuSql(table));
        files.add(generateRouteSnippet(table));
        files.add(generateReadme(table));
        return files;
    }

    public CodegenFileView generateCreateTableSql(GenTableView table) {
        var lines = table.columns().stream()
                .sorted(Comparator.comparingInt(GenColumnView::sort))
                .map(col -> {
                    var comment = col.columnComment() == null || col.columnComment().isBlank()
                            ? ""
                            : " -- " + col.columnComment();
                    if (col.isPk() == 1) {
                        return "  " + col.columnName() + " " + mysqlType(col.columnType(), col.javaType()) + " PRIMARY KEY" + comment;
                    }
                    var nullable = col.isRequired() == 1 ? "NOT NULL" : "NULL";
                    var commentText = col.columnComment() == null || col.columnComment().isBlank()
                            ? ""
                            : " COMMENT '" + col.columnComment().replace("'", "''") + "'";
                    return "  " + col.columnName() + " " + mysqlType(col.columnType(), col.javaType()) + " " + nullable + commentText;
                })
                .collect(Collectors.joining(",\n"));

        var content = "-- " + (table.tableComment() == null ? table.tableName() : table.tableComment()) + "\n"
                + "CREATE TABLE IF NOT EXISTS " + table.tableName() + " (\n"
                + lines + "\n"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='" + (table.tableComment() == null ? table.functionName() : table.tableComment()).replace("'", "''") + "';\n";

        return new CodegenFileView(
                table.tableName() + ".sql",
                "docs/generated/" + table.tableName() + "-create.sql",
                "sql",
                content
        );
    }

    public List<ScaffoldChecklistItem> buildScaffoldChecklist(GenTableView table, List<String> filePaths) {
        return List.of(
                new ScaffoldChecklistItem(1, "????", "?? Entity / Mapper / Service / Controller ? " + table.packageName().replace('.', '/')),
                new ScaffoldChecklistItem(2, "?? API", "?? " + table.businessName() + ".ts ? platform-web/src/api/"),
                new ScaffoldChecklistItem(3, "????", "?? " + table.className() + "View.vue ? platform-web/src/views/" + table.moduleName() + "/"),
                new ScaffoldChecklistItem(4, "????", "? route.ts.snippet ??? router/dynamic.ts"),
                new ScaffoldChecklistItem(5, "?????", "?? menu.sql ????" + table.functionName() + "?????"),
                new ScaffoldChecklistItem(6, "????", "? " + filePaths.size() + " ?????? /" + table.moduleName() + "/" + table.businessName())
        );
    }

    private CodegenFileView generateEntity(GenTableView table) {
        var fields = table.columns().stream()
                .map(col -> "    private " + col.javaType() + " " + col.javaField() + ";")
                .collect(Collectors.joining("\n"));
        var getters = table.columns().stream()
                .map(col -> {
                    var cap = capitalize(col.javaField());
                    return "\n    public " + col.javaType() + " get" + cap + "() {\n        return " + col.javaField() + ";\n    }\n\n    public void set" + cap + "(" + col.javaType() + " " + col.javaField() + ") {\n        this." + col.javaField() + " = " + col.javaField() + ";\n    }";
                })
                .collect(Collectors.joining("\n"));

        var content = "package " + table.packageName() + ".entity;\n\n"
                + "import com.mybatisflex.annotation.Id;\n"
                + "import com.mybatisflex.annotation.Table;\n"
                + javaImports(table) + "\n"
                + "@Table(\"" + table.tableName() + "\")\n"
                + "public class " + table.className() + " {\n"
                + fields + "\n"
                + getters + "\n"
                + "}\n";

        return new CodegenFileView(
                table.className() + ".java",
                backendBasePath(table) + "/entity/" + table.className() + ".java",
                "java",
                content
        );
    }

    private CodegenFileView generateMapper(GenTableView table) {
        var content = "package " + table.packageName() + ".mapper;\n\n"
                + "import com.mybatisflex.core.BaseMapper;\n"
                + "import " + table.packageName() + ".entity." + table.className() + ";\n"
                + "import org.apache.ibatis.annotations.Mapper;\n\n"
                + "@Mapper\n"
                + "public interface " + table.className() + "Mapper extends BaseMapper<" + table.className() + "> {\n"
                + "}\n";

        return new CodegenFileView(
                table.className() + "Mapper.java",
                backendBasePath(table) + "/mapper/" + table.className() + "Mapper.java",
                "java",
                content
        );
    }

    private CodegenFileView generateService(GenTableView table) {
        var pkField = table.columns().stream().filter(col -> col.isPk() == 1).map(GenColumnView::javaField).findFirst().orElse("id");
        var pkCap = capitalize(pkField);
        var content = "package " + table.packageName() + ".service;\n\n"
                + "import com.mybatisflex.core.paginate.Page;\n"
                + "import com.mybatisflex.core.query.QueryWrapper;\n"
                + "import " + table.packageName() + ".entity." + table.className() + ";\n"
                + "import " + table.packageName() + ".mapper." + table.className() + "Mapper;\n"
                + "import com.somirk.platform.shared.api.PageResult;\n"
                + "import org.springframework.stereotype.Service;\n"
                + "import org.springframework.transaction.annotation.Transactional;\n\n"
                + "import java.util.List;\n"
                + "import java.util.UUID;\n\n"
                + "@Service\n"
                + "public class " + table.className() + "Service {\n\n"
                + "    private final " + table.className() + "Mapper mapper;\n\n"
                + "    public " + table.className() + "Service(" + table.className() + "Mapper mapper) {\n"
                + "        this.mapper = mapper;\n"
                + "    }\n\n"
                + "    public PageResult<" + table.className() + "> page(int page, int pageSize) {\n"
                + "        Page<" + table.className() + "> result = mapper.paginate(page, pageSize, QueryWrapper.create().orderBy(\"" + pkField + "\", false));\n"
                + "        return PageResult.of(result.getRecords(), result.getTotalRow(), page, pageSize);\n"
                + "    }\n\n"
                + "    public List<" + table.className() + "> list() {\n"
                + "        return mapper.selectListByQuery(QueryWrapper.create().orderBy(\"" + pkField + "\", false));\n"
                + "    }\n\n"
                + "    public " + table.className() + " get(UUID id) {\n"
                + "        return mapper.selectOneById(id);\n"
                + "    }\n\n"
                + "    @Transactional\n"
                + "    public " + table.className() + " create(" + table.className() + " body) {\n"
                + "        mapper.insert(body);\n"
                + "        return body;\n"
                + "    }\n\n"
                + "    @Transactional\n"
                + "    public " + table.className() + " update(UUID id, " + table.className() + " body) {\n"
                + "        body.set" + pkCap + "(id);\n"
                + "        mapper.update(body);\n"
                + "        return body;\n"
                + "    }\n\n"
                + "    @Transactional\n"
                + "    public void remove(UUID id) {\n"
                + "        mapper.deleteById(id);\n"
                + "    }\n"
                + "}\n";

        return new CodegenFileView(
                table.className() + "Service.java",
                backendBasePath(table) + "/service/" + table.className() + "Service.java",
                "java",
                content
        );
    }

    private CodegenFileView generateController(GenTableView table) {
        var content = "package " + table.packageName() + ".web;\n\n"
                + "import " + table.packageName() + ".entity." + table.className() + ";\n"
                + "import " + table.packageName() + ".service." + table.className() + "Service;\n"
                + "import com.somirk.platform.shared.api.PageResult;\n"
                + "import org.springframework.security.access.prepost.PreAuthorize;\n"
                + "import org.springframework.web.bind.annotation.*;\n\n"
                + "import java.util.List;\n"
                + "import java.util.UUID;\n\n"
                + "@RestController\n"
                + "@RequestMapping(\"/api/v1/" + table.moduleName() + "/" + table.businessName() + "\")\n"
                + "public class " + table.className() + "Controller {\n\n"
                + "    private final " + table.className() + "Service service;\n\n"
                + "    public " + table.className() + "Controller(" + table.className() + "Service service) {\n"
                + "        this.service = service;\n"
                + "    }\n\n"
                + "    @GetMapping(\"/page\")\n"
                + "    @PreAuthorize(\"@permission.check('system:" + table.businessName() + ":list')\")\n"
                + "    PageResult<" + table.className() + "> page(@RequestParam(defaultValue = \"1\") int page,\n"
                + "                                               @RequestParam(defaultValue = \"10\") int pageSize) {\n"
                + "        return service.page(page, pageSize);\n"
                + "    }\n\n"
                + "    @GetMapping\n"
                + "    @PreAuthorize(\"@permission.check('system:" + table.businessName() + ":list')\")\n"
                + "    List<" + table.className() + "> list() {\n"
                + "        return service.list();\n"
                + "    }\n\n"
                + "    @GetMapping(\"/{id}\")\n"
                + "    @PreAuthorize(\"@permission.check('system:" + table.businessName() + ":list')\")\n"
                + "    " + table.className() + " get(@PathVariable UUID id) {\n"
                + "        return service.get(id);\n"
                + "    }\n\n"
                + "    @PostMapping\n"
                + "    @PreAuthorize(\"@permission.check('system:" + table.businessName() + ":add')\")\n"
                + "    " + table.className() + " create(@RequestBody " + table.className() + " body) {\n"
                + "        return service.create(body);\n"
                + "    }\n\n"
                + "    @PutMapping(\"/{id}\")\n"
                + "    @PreAuthorize(\"@permission.check('system:" + table.businessName() + ":edit')\")\n"
                + "    " + table.className() + " update(@PathVariable UUID id, @RequestBody " + table.className() + " body) {\n"
                + "        return service.update(id, body);\n"
                + "    }\n\n"
                + "    @DeleteMapping(\"/{id}\")\n"
                + "    @PreAuthorize(\"@permission.check('system:" + table.businessName() + ":delete')\")\n"
                + "    void remove(@PathVariable UUID id) {\n"
                + "        service.remove(id);\n"
                + "    }\n"
                + "}\n";

        return new CodegenFileView(
                table.className() + "Controller.java",
                backendBasePath(table) + "/web/" + table.className() + "Controller.java",
                "java",
                content
        );
    }

    private CodegenFileView generateApiTs(GenTableView table) {
        var ifaceFields = table.columns().stream()
                .filter(col -> col.isList() == 1 || col.isInsert() == 1 || col.isEdit() == 1)
                .map(col -> "  " + col.javaField() + (col.isRequired() == 1 ? "" : "?") + ": " + tsType(col.javaType()))
                .collect(Collectors.joining("\n"));

        var content = "import { api, type PageResult } from './client'\n\n"
                + "export interface " + table.className() + " {\n"
                + ifaceFields + "\n"
                + "}\n\n"
                + "export const " + table.businessName() + "Api = {\n"
                + "  page: (params: { page?: number; size?: number }) => {\n"
                + "    const search = new URLSearchParams()\n"
                + "    Object.entries(params).forEach(([key, value]) => {\n"
                + "      if (value !== undefined && value !== null && value !== '') search.set(key, String(value))\n"
                + "    })\n"
                + "    const qs = search.toString()\n"
                + "    return api<PageResult<" + table.className() + ">>(`/api/v1/" + table.moduleName() + "/" + table.businessName() + "/page${qs ? `?${qs}` : ''}`)\n"
                + "  },\n"
                + "  list: () => api<" + table.className() + "[]>(`/api/v1/" + table.moduleName() + "/" + table.businessName() + "`),\n"
                + "  get: (id: string) => api<" + table.className() + ">(`/api/v1/" + table.moduleName() + "/" + table.businessName() + "/${id}`),\n"
                + "  create: (body: Partial<" + table.className() + ">) => api<" + table.className() + ">(`/api/v1/" + table.moduleName() + "/" + table.businessName() + "`, {\n"
                + "    method: 'POST',\n"
                + "    headers: { 'Content-Type': 'application/json' },\n"
                + "    body: JSON.stringify(body)\n"
                + "  }),\n"
                + "  update: (id: string, body: Partial<" + table.className() + ">) => api<" + table.className() + ">(`/api/v1/" + table.moduleName() + "/" + table.businessName() + "/${id}`, {\n"
                + "    method: 'PUT',\n"
                + "    headers: { 'Content-Type': 'application/json' },\n"
                + "    body: JSON.stringify(body)\n"
                + "  }),\n"
                + "  remove: (id: string) => api<void>(`/api/v1/" + table.moduleName() + "/" + table.businessName() + "/${id}`, { method: 'DELETE' })\n"
                + "}\n";

        return new CodegenFileView(
                table.businessName() + ".ts",
                "platform-web/src/api/" + table.businessName() + ".ts",
                "typescript",
                content
        );
    }

    private CodegenFileView generateVuePage(GenTableView table) {
        var cols = listColumns(table);
        var queries = queryColumns(table);
        var forms = formColumns(table);
        var grid = "grid".equals(table.formLayout());
        var tableCols = cols.stream().map(this::renderTableColumn).collect(Collectors.joining(",\n"));
        var searchFields = queries.stream().map(this::renderSearchField).collect(Collectors.joining("\n"));
        var formItems = forms.stream().map(col -> renderFormField(col, grid)).collect(Collectors.joining("\n"));
        var formDataInit = forms.stream().map(col -> "  " + col.javaField() + ": " + defaultValue(col)).collect(Collectors.joining(",\n"));
        var searchInit = queries.stream()
                .map(col -> "  " + col.javaField() + ": " + ("Boolean".equals(col.javaType()) ? "null" : "''"))
                .collect(Collectors.joining(",\n"));

        var content = "<script setup lang=\"ts\">\n"
                + "// Generated page for " + table.functionName() + "\n"
                + "import { onMounted, reactive, ref } from 'vue'\n"
                + "import { NButton, NDataTable, NForm, NFormItem, NInput, NModal, NPagination, NSpace, useMessage, type DataTableColumns } from 'naive-ui'\n"
                + "import PageShell from '@/components/PageShell.vue'\n"
                + "import { " + table.businessName() + "Api, type " + table.className() + " } from '@/api/" + table.businessName() + "'\n\n"
                + "const message = useMessage()\n"
                + "const rows = ref<" + table.className() + "[]>([])\n"
                + "const loading = ref(false)\n"
                + "const showModal = ref(false)\n"
                + "const pagination = reactive({ page: 1, pageSize: 10, itemCount: 0 })\n"
                + "const searchForm = reactive({" + (searchInit.isBlank() ? "" : "\n" + searchInit) + "\n})\n"
                + "const formData = reactive<Partial<" + table.className() + ">>({" + (formDataInit.isBlank() ? "" : "\n" + formDataInit) + "\n})\n\n"
                + "const columns: DataTableColumns<" + table.className() + "> = [\n"
                + tableCols + "\n"
                + "]\n\n"
                + "async function load() {\n"
                + "  loading.value = true\n"
                + "  try {\n"
                + "    const res = await " + table.businessName() + "Api.page({ page: pagination.page, size: pagination.pageSize })\n"
                + "    rows.value = res.records\n"
                + "    pagination.itemCount = res.total\n"
                + "  } finally {\n"
                + "    loading.value = false\n"
                + "  }\n"
                + "}\n\n"
                + "onMounted(() => { void load() })\n"
                + "</script>\n\n"
                + "<template>\n"
                + "  <PageShell :title=\"'" + table.functionName() + "'\" :description=\"'" + table.tableComment() + "??'\">\n"
                + "    <div class=\"search-form\">\n"
                + "      <NForm inline label-placement=\"left\">\n"
                + (searchFields.isBlank() ? "        <!-- ?????????????? -->\n" : searchFields + "\n")
                + "      </NForm>\n"
                + "    </div>\n"
                + "    <NDataTable :columns=\"columns\" :data=\"rows\" :loading=\"loading\" />\n"
                + "    <div class=\"pagination-container\">\n"
                + "      <NPagination v-model:page=\"pagination.page\" v-model:page-size=\"pagination.pageSize\" :item-count=\"pagination.itemCount\" @update:page=\"load\" />\n"
                + "    </div>\n"
                + "    <NModal v-model:show=\"showModal\" preset=\"card\" :title=\"'??" + table.functionName() + "'\">\n"
                + "      <NForm :model=\"formData\" label-placement=\"left\" label-width=\"96\">\n"
                + formItems + "\n"
                + "      </NForm>\n"
                + "    </NModal>\n"
                + "  </PageShell>\n"
                + "</template>\n";

        return new CodegenFileView(
                table.className() + "View.vue",
                "platform-web/src/views/" + table.moduleName() + "/" + table.className() + "View.vue",
                "html",
                content
        );
    }

    private CodegenFileView generateMenuSql(GenTableView table) {
        var parent = table.parentMenuId() == null || table.parentMenuId().isBlank() ? "NULL" : "'" + table.parentMenuId() + "'";
        var content = "-- " + table.functionName() + " ??\n"
                + "INSERT INTO sys_navigation (id, parent_id, name, type, sort, path, icon, permission, visible)\n"
                + "VALUES (\n"
                + "  gen_random_uuid(),\n"
                + "  " + parent + ",\n"
                + "  '" + table.functionName() + "',\n"
                + "  'ROUTE',\n"
                + "  99,\n"
                + "  '/" + table.moduleName() + "/" + table.businessName() + "',\n"
                + "  'DocumentTextOutline',\n"
                + "  '" + table.moduleName() + ":" + table.businessName() + ":list',\n"
                + "  true\n"
                + ");\n";

        return new CodegenFileView(
                "menu.sql",
                "docs/generated/" + table.tableName() + "-menu.sql",
                "sql",
                content
        );
    }

    private CodegenFileView generateRouteSnippet(GenTableView table) {
        var content = "// ? platform-web/src/router/dynamic.ts ? knownViews ????\n"
                + "'/" + table.moduleName() + "/" + table.businessName() + "': () => import('@/views/" + table.moduleName() + "/" + table.className() + "View.vue'),\n";

        return new CodegenFileView(
                "route.ts.snippet",
                "docs/generated/" + table.tableName() + "-route.ts.snippet",
                "typescript",
                content
        );
    }

    private CodegenFileView generateReadme(GenTableView table) {
        var fieldLines = table.columns().stream()
                .map(col -> "- `" + col.columnName() + "` (" + col.columnComment() + ") ? ??:"
                        + (col.isList() == 1 ? "Y" : "N")
                        + " ??:" + (col.isInsert() == 1 || col.isEdit() == 1 ? "Y" : "N")
                        + " ??:" + (col.isQuery() == 1 ? "Y" : "N")
                        + " ??:" + col.htmlType()
                        + (col.dictType() == null ? "" : " ??:" + col.dictType()))
                .collect(Collectors.joining("\n"));

        var content = "# " + table.functionName() + " ?????\n\n"
                + "## ????\n"
                + "- ???`" + table.tableName() + "`\n"
                + "- ???`" + table.className() + "`\n"
                + "- ???`" + table.moduleName() + "`\n"
                + "- ???`" + table.packageName() + "`\n"
                + "- ???`" + table.preset() + "`\n"
                + "- ????`" + (table.parentMenuId() == null ? "???" : table.parentMenuId()) + "`\n\n"
                + "## ????\n"
                + fieldLines + "\n";

        return new CodegenFileView(
                "README.md",
                "docs/generated/" + table.tableName() + "-README.md",
                "markdown",
                content
        );
    }

    private List<GenColumnView> listColumns(GenTableView table) {
        return table.columns().stream().filter(col -> col.isList() == 1).sorted(Comparator.comparingInt(GenColumnView::sort)).toList();
    }

    private List<GenColumnView> formColumns(GenTableView table) {
        return table.columns().stream().filter(col -> col.isInsert() == 1 || col.isEdit() == 1).sorted(Comparator.comparingInt(GenColumnView::sort)).toList();
    }

    private List<GenColumnView> queryColumns(GenTableView table) {
        return table.columns().stream().filter(col -> col.isQuery() == 1).sorted(Comparator.comparingInt(GenColumnView::sort)).toList();
    }

    private String javaImports(GenTableView table) {
        Set<String> types = new HashSet<>();
        table.columns().forEach(col -> types.add(col.javaType()));
        var lines = new ArrayList<String>();
        if (types.contains("UUID")) lines.add("import java.util.UUID;");
        if (types.contains("Instant") || types.contains("LocalDateTime")) lines.add("import java.time.Instant;");
        if (types.contains("BigDecimal")) lines.add("import java.math.BigDecimal;");
        return String.join("\n", lines) + (lines.isEmpty() ? "" : "\n");
    }

    private String backendBasePath(GenTableView table) {
        return "platform-backend/platform-core/src/main/java/" + table.packageName().replace('.', '/');
    }

    private String mysqlType(String columnType, String javaType) {
        var type = columnType.toLowerCase(Locale.ROOT);
        if (type.contains("uuid") || "UUID".equals(javaType)) return "CHAR(36)";
        if (type.contains("varchar")) return columnType.toUpperCase(Locale.ROOT);
        if (type.contains("text")) return "TEXT";
        if (type.contains("tinyint") || type.contains("bool")) return "TINYINT(1)";
        if (type.contains("int")) return "INT";
        if (type.contains("bigint") || "Long".equals(javaType)) return "BIGINT";
        if (type.contains("decimal") || type.contains("numeric")) return columnType.toUpperCase(Locale.ROOT);
        if (type.contains("timestamp") || type.contains("datetime") || "Instant".equals(javaType) || "LocalDateTime".equals(javaType)) {
            return "DATETIME";
        }
        if ("Integer".equals(javaType)) return "INT";
        if ("Boolean".equals(javaType)) return "TINYINT(1)";
        return "VARCHAR(255)";
    }

    private String pgType(String columnType, String javaType) {
        return mysqlType(columnType, javaType);
    }

    private String tsType(String javaType) {
        if ("Integer".equals(javaType) || "Long".equals(javaType)) return "number";
        if ("Boolean".equals(javaType)) return "boolean";
        return "string";
    }

    private String defaultValue(GenColumnView col) {
        if ("Boolean".equals(col.javaType())) return "false";
        if ("Integer".equals(col.javaType()) || "Long".equals(col.javaType())) return "0";
        return "''";
    }

    private String renderTableColumn(GenColumnView col) {
        return "  { title: '" + col.columnComment() + "', key: '" + col.javaField() + "', ellipsis: { tooltip: true } }";
    }

    private String renderSearchField(GenColumnView col) {
        return "        <NFormItem label=\"" + col.columnComment() + "\">\n"
                + "          <NInput v-model:value=\"searchForm." + col.javaField() + "\" placeholder=\"???" + col.columnComment() + "\" clearable />\n"
                + "        </NFormItem>";
    }

    private String renderFormField(GenColumnView col, boolean grid) {
        var inner = "        <NFormItem label=\"" + col.columnComment() + "\" path=\"" + col.javaField() + "\">\n"
                + "          <NInput v-model:value=\"formData." + col.javaField() + "\" placeholder=\"???" + col.columnComment() + "\" />\n"
                + "        </NFormItem>";
        if (grid) {
            return "          <NGi>\n            " + inner + "\n          </NGi>";
        }
        return inner;
    }

    private String capitalize(String value) {
        if (value == null || value.isEmpty()) return value;
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}
