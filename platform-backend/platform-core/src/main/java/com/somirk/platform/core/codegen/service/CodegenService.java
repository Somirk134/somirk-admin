package com.somirk.platform.core.codegen.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.codegen.entity.GenColumnEntity;
import com.somirk.platform.core.codegen.entity.GenTableEntity;
import com.somirk.platform.core.codegen.mapper.CodegenMetadataMapper;
import com.somirk.platform.core.codegen.mapper.GenColumnMapper;
import com.somirk.platform.core.codegen.mapper.GenTableMapper;
import com.somirk.platform.core.codegen.model.CodegenDownloadResponse;
import com.somirk.platform.core.codegen.model.CodegenDdlResponse;
import com.somirk.platform.core.codegen.model.CodegenPageResult;
import com.somirk.platform.core.codegen.model.CodegenPreviewResponse;
import com.somirk.platform.core.codegen.model.DatabaseTableView;
import com.somirk.platform.core.codegen.model.GenColumnView;
import com.somirk.platform.core.codegen.model.GenTableView;
import com.somirk.platform.core.codegen.model.GenerateResultView;
import com.somirk.platform.core.codegen.support.CodegenImportSupport;
import com.somirk.platform.core.codegen.support.CodegenViewAssembler;
import com.somirk.platform.core.identity.model.PlatformUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class CodegenService {
    private final GenTableMapper tableMapper;
    private final GenColumnMapper columnMapper;
    private final CodegenMetadataMapper metadataMapper;
    private final CodegenTemplateService templateService;

    public CodegenService(
            GenTableMapper tableMapper,
            GenColumnMapper columnMapper,
            CodegenMetadataMapper metadataMapper,
            CodegenTemplateService templateService) {
        this.tableMapper = tableMapper;
        this.columnMapper = columnMapper;
        this.metadataMapper = metadataMapper;
        this.templateService = templateService;
    }

    public CodegenPageResult<DatabaseTableView> listDatabaseTables(int page, int pageSize, String tableName) {
        var imported = importedTableNames();
        var keyword = tableName == null ? "" : tableName.trim().toLowerCase(Locale.ROOT);
        var filtered = metadataMapper.selectDatabaseTables().stream()
                .filter(item -> !imported.contains(item.tableName()))
                .filter(item -> keyword.isEmpty()
                        || item.tableName().toLowerCase(Locale.ROOT).contains(keyword)
                        || (item.tableComment() != null && item.tableComment().contains(tableName.trim())))
                .toList();
        return paginate(filtered, page, pageSize);
    }

    public CodegenPageResult<GenTableView> pageImportedTables(int page, int pageSize, String tableName) {
        var keyword = tableName == null ? "" : tableName.trim().toLowerCase(Locale.ROOT);
        var tables = tableMapper.selectListByQuery(QueryWrapper.create().orderBy("created_at", false));
        var filtered = tables.stream()
                .filter(item -> keyword.isEmpty()
                        || item.getTableName().toLowerCase(Locale.ROOT).contains(keyword)
                        || (item.getTableComment() != null && item.getTableComment().contains(tableName.trim())))
                .map(this::loadTableView)
                .toList();
        return paginate(filtered, page, pageSize);
    }

    public GenTableView getTable(UUID id) {
        return loadTableView(requireTable(id));
    }

    @Transactional
    public void updateTable(UUID id, GenTableView request) {
        var table = requireTable(id);
        applyTableFields(table, request);
        table.setUpdatedAt(Instant.now());
        tableMapper.update(table);
        if (request.columns() != null) {
            columnMapper.deleteByQuery(QueryWrapper.create().where("table_id = ?", id));
            saveColumns(id, request.columns());
        }
    }

    @Transactional
    public void removeTables(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (var id : ids) {
            columnMapper.deleteByQuery(QueryWrapper.create().where("table_id = ?", id));
            tableMapper.deleteById(id);
        }
    }

    @Transactional
    public int importTables(List<String> tableNames) {
        if (tableNames == null || tableNames.isEmpty()) {
            return 0;
        }
        var imported = importedTableNames();
        var author = currentAuthor();
        var count = 0;
        for (var tableName : tableNames) {
            if (tableName == null || tableName.isBlank() || imported.contains(tableName)) {
                continue;
            }
            var columns = metadataMapper.selectTableColumns(tableName);
            if (columns.isEmpty()) {
                continue;
            }
            var meta = metadataMapper.selectDatabaseTables().stream()
                    .filter(item -> item.tableName().equals(tableName))
                    .findFirst()
                    .orElse(new DatabaseTableView(tableName, "", null));
            var defaults = CodegenImportSupport.buildImportDefaults(tableName, meta.tableComment(), columns, author);
            @SuppressWarnings("unchecked")
            var columnViews = (List<GenColumnView>) defaults.get("columns");
            var table = new GenTableEntity();
            var id = UUID.randomUUID();
            table.setId(id);
            table.setTableName(tableName);
            table.setTableComment((String) defaults.get("tableComment"));
            table.setClassName((String) defaults.get("className"));
            table.setModuleName((String) defaults.get("moduleName"));
            table.setBusinessName((String) defaults.get("businessName"));
            table.setFunctionName((String) defaults.get("functionName"));
            table.setPackageName((String) defaults.get("packageName"));
            table.setAuthor((String) defaults.get("author"));
            table.setPreset((String) defaults.get("preset"));
            table.setFormLayout((String) defaults.get("formLayout"));
            table.setGenType((String) defaults.get("genType"));
            table.setParentMenuId((String) defaults.get("parentMenuId"));
            table.setGenPath((String) defaults.get("genPath"));
            table.setRemark((String) defaults.get("remark"));
            var now = Instant.now();
            table.setCreatedAt(now);
            table.setUpdatedAt(now);
            tableMapper.insert(table);
            saveColumns(id, columnViews);
            imported.add(tableName);
            count++;
        }
        return count;
    }

    @Transactional
    public void syncTable(UUID id) {
        var table = requireTable(id);
        var columns = metadataMapper.selectTableColumns(table.getTableName());
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("源数据表不存在");
        }
        var meta = metadataMapper.selectDatabaseTables().stream()
                .filter(item -> item.tableName().equals(table.getTableName()))
                .findFirst()
                .orElse(new DatabaseTableView(table.getTableName(), table.getTableComment(), null));
        var defaults = CodegenImportSupport.buildImportDefaults(
                table.getTableName(), meta.tableComment(), columns, table.getAuthor());
        @SuppressWarnings("unchecked")
        var columnViews = (List<GenColumnView>) defaults.get("columns");
        columnMapper.deleteByQuery(QueryWrapper.create().where("table_id = ?", id));
        saveColumns(id, columnViews);
        table.setUpdatedAt(Instant.now());
        tableMapper.update(table);
    }

    public CodegenDdlResponse ddl(UUID id) {
        var table = loadTableView(requireTable(id));
        return new CodegenDdlResponse(templateService.generateCreateTableSql(table));
    }

    public CodegenPreviewResponse preview(UUID id) {
        var table = loadTableView(requireTable(id));
        return new CodegenPreviewResponse(templateService.generateCodegenFiles(table));
    }

    public GenerateResultView generate(UUID id, String mode) {
        var table = loadTableView(requireTable(id));
        var files = templateService.generateCodegenFiles(table);
        var paths = files.stream().map(file -> file.path()).toList();
        var message = "download".equals(mode)
                ? "代码 ZIP 已准备完成，请下载后按 README 落地"
                : "脚手架清单已生成，请按步骤将文件复制到项目中";
        return new GenerateResultView(paths, templateService.buildScaffoldChecklist(table, paths), message);
    }

    public CodegenDownloadResponse downloadBatch(List<String> ids) {
        var files = new ArrayList<com.somirk.platform.core.codegen.model.CodegenFileView>();
        if (ids != null) {
            for (var idText : ids) {
                if (idText == null || idText.isBlank()) {
                    continue;
                }
                var table = loadTableView(requireTable(UUID.fromString(idText)));
                files.addAll(templateService.generateCodegenFiles(table));
            }
        }
        return new CodegenDownloadResponse(files);
    }

    private GenTableEntity requireTable(UUID id) {
        var table = tableMapper.selectOneById(id);
        if (table == null) {
            throw new IllegalArgumentException("生成配置不存在");
        }
        return table;
    }

    private GenTableView loadTableView(GenTableEntity table) {
        var columns = columnMapper.selectListByQuery(
                QueryWrapper.create().where("table_id = ?", table.getId()).orderBy("sort", true));
        return CodegenViewAssembler.toView(table, columns);
    }

    private void saveColumns(UUID tableId, List<GenColumnView> columns) {
        for (var column : columns) {
            columnMapper.insert(CodegenViewAssembler.toColumnEntity(tableId, column));
        }
    }

    private void applyTableFields(GenTableEntity table, GenTableView request) {
        if (request.tableName() != null) table.setTableName(request.tableName());
        if (request.tableComment() != null) table.setTableComment(request.tableComment());
        if (request.className() != null) table.setClassName(request.className());
        if (request.moduleName() != null) table.setModuleName(request.moduleName());
        if (request.businessName() != null) table.setBusinessName(request.businessName());
        if (request.functionName() != null) table.setFunctionName(request.functionName());
        if (request.packageName() != null) table.setPackageName(request.packageName());
        if (request.author() != null) table.setAuthor(request.author());
        if (request.preset() != null) table.setPreset(request.preset());
        if (request.formLayout() != null) table.setFormLayout(request.formLayout());
        if (request.genType() != null) table.setGenType(request.genType());
        if (request.parentMenuId() != null) table.setParentMenuId(request.parentMenuId());
        if (request.genPath() != null) table.setGenPath(request.genPath());
        if (request.remark() != null) table.setRemark(request.remark());
    }

    private Set<String> importedTableNames() {
        var names = new HashSet<String>();
        tableMapper.selectListByQuery(QueryWrapper.create()).forEach(table -> names.add(table.getTableName()));
        return names;
    }

    private String currentAuthor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof PlatformUserDetails principal) {
            var displayName = principal.getDisplayName();
            if (displayName != null && !displayName.isBlank()) {
                return displayName;
            }
        }
        return "Somirk";
    }

    private <T> CodegenPageResult<T> paginate(List<T> items, int page, int pageSize) {
        var safePage = Math.max(page, 1);
        var safeSize = Math.max(pageSize, 1);
        var start = (safePage - 1) * safeSize;
        var end = Math.min(start + safeSize, items.size());
        var records = start >= items.size() ? List.<T>of() : items.subList(start, end);
        return new CodegenPageResult<>(records, items.size());
    }
}
