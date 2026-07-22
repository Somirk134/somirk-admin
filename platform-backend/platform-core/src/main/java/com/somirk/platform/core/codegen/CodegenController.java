package com.somirk.platform.core.codegen;

import com.somirk.platform.core.codegen.model.CodegenDownloadRequest;
import com.somirk.platform.core.codegen.model.CodegenDownloadResponse;
import com.somirk.platform.core.codegen.model.CodegenDdlResponse;
import com.somirk.platform.core.codegen.model.CodegenGenerateRequest;
import com.somirk.platform.core.codegen.model.CodegenImportRequest;
import com.somirk.platform.shared.api.PageResult;
import com.somirk.platform.core.codegen.model.CodegenPreviewResponse;
import com.somirk.platform.core.codegen.model.DatabaseTableView;
import com.somirk.platform.core.codegen.model.GenTableView;
import com.somirk.platform.core.codegen.model.GenerateResultView;
import com.somirk.platform.core.codegen.service.CodegenService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/codegen")
public class CodegenController {
    private final CodegenService codegenService;

    public CodegenController(CodegenService codegenService) {
        this.codegenService = codegenService;
    }

    @GetMapping("/db-tables")
    @PreAuthorize("@permission.check('dev:codegen:view')")
    PageResult<DatabaseTableView> dbTables(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String tableName) {
        return codegenService.listDatabaseTables(page, pageSize, tableName);
    }

    @GetMapping("/page")
    @PreAuthorize("@permission.check('dev:codegen:view')")
    PageResult<GenTableView> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String tableName) {
        return codegenService.pageImportedTables(page, pageSize, tableName);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@permission.check('dev:codegen:view')")
    GenTableView get(@PathVariable UUID id) {
        return codegenService.getTable(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('dev:codegen:edit')")
    void update(@PathVariable UUID id, @RequestBody GenTableView body) {
        codegenService.updateTable(id, body);
        
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@permission.check('dev:codegen:remove')")
    void remove(@PathVariable String ids) {
        var idList = Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(UUID::fromString)
                .toList();
        codegenService.removeTables(idList);
        
    }

    @PostMapping("/import")
    @PreAuthorize("@permission.check('dev:codegen:import')")
    Integer importTables(@RequestBody CodegenImportRequest request) {
        var tables = request == null || request.tables() == null ? List.<String>of() : request.tables();
        return codegenService.importTables(tables);
    }

    @PostMapping("/sync/{id}")
    @PreAuthorize("@permission.check('dev:codegen:edit')")
    void sync(@PathVariable UUID id) {
        codegenService.syncTable(id);
        
    }

    @GetMapping("/ddl/{id}")
    @PreAuthorize("@permission.check('dev:codegen:edit')")
    CodegenDdlResponse ddl(@PathVariable UUID id) {
        return codegenService.ddl(id);
    }

    @GetMapping("/preview/{id}")
    @PreAuthorize("@permission.check('dev:codegen:preview')")
    CodegenPreviewResponse preview(@PathVariable UUID id) {
        return codegenService.preview(id);
    }

    @PostMapping("/generate/{id}")
    @PreAuthorize("@permission.check('dev:codegen:generate')")
    GenerateResultView generate(@PathVariable UUID id, @RequestBody CodegenGenerateRequest request) {
        var mode = request == null ? null : request.mode();
        return codegenService.generate(id, mode);
    }

    @PostMapping("/download")
    @PreAuthorize("@permission.check('dev:codegen:generate')")
    CodegenDownloadResponse download(@RequestBody CodegenDownloadRequest request) {
        var ids = request == null || request.ids() == null ? List.<String>of() : request.ids();
        return codegenService.downloadBatch(ids);
    }
}
