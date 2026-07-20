package com.somirk.platform.core.codegen;

import com.somirk.platform.core.codegen.model.CodegenDownloadRequest;
import com.somirk.platform.core.codegen.model.CodegenDownloadResponse;
import com.somirk.platform.core.codegen.model.CodegenDdlResponse;
import com.somirk.platform.core.codegen.model.CodegenGenerateRequest;
import com.somirk.platform.core.codegen.model.CodegenImportRequest;
import com.somirk.platform.core.codegen.model.CodegenPageResult;
import com.somirk.platform.core.codegen.model.CodegenPreviewResponse;
import com.somirk.platform.core.codegen.model.DatabaseTableView;
import com.somirk.platform.core.codegen.model.GenTableView;
import com.somirk.platform.core.codegen.model.GenerateResultView;
import com.somirk.platform.core.codegen.service.CodegenService;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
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
    ApiResponse<CodegenPageResult<DatabaseTableView>> dbTables(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String tableName) {
        return ApiResponse.ok(codegenService.listDatabaseTables(page, pageSize, tableName), TraceId.current());
    }

    @GetMapping("/page")
    @PreAuthorize("@permission.check('dev:codegen:view')")
    ApiResponse<CodegenPageResult<GenTableView>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String tableName) {
        return ApiResponse.ok(codegenService.pageImportedTables(page, pageSize, tableName), TraceId.current());
    }

    @GetMapping("/{id}")
    @PreAuthorize("@permission.check('dev:codegen:view')")
    ApiResponse<GenTableView> get(@PathVariable UUID id) {
        return ApiResponse.ok(codegenService.getTable(id), TraceId.current());
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('dev:codegen:edit')")
    ApiResponse<Void> update(@PathVariable UUID id, @RequestBody GenTableView body) {
        codegenService.updateTable(id, body);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/{ids}")
    @PreAuthorize("@permission.check('dev:codegen:remove')")
    ApiResponse<Void> remove(@PathVariable String ids) {
        var idList = Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(UUID::fromString)
                .toList();
        codegenService.removeTables(idList);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/import")
    @PreAuthorize("@permission.check('dev:codegen:import')")
    ApiResponse<Integer> importTables(@RequestBody CodegenImportRequest request) {
        var tables = request == null || request.tables() == null ? List.<String>of() : request.tables();
        return ApiResponse.ok(codegenService.importTables(tables), TraceId.current());
    }

    @PostMapping("/sync/{id}")
    @PreAuthorize("@permission.check('dev:codegen:edit')")
    ApiResponse<Void> sync(@PathVariable UUID id) {
        codegenService.syncTable(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @GetMapping("/ddl/{id}")
    @PreAuthorize("@permission.check('dev:codegen:edit')")
    ApiResponse<CodegenDdlResponse> ddl(@PathVariable UUID id) {
        return ApiResponse.ok(codegenService.ddl(id), TraceId.current());
    }

    @GetMapping("/preview/{id}")
    @PreAuthorize("@permission.check('dev:codegen:preview')")
    ApiResponse<CodegenPreviewResponse> preview(@PathVariable UUID id) {
        return ApiResponse.ok(codegenService.preview(id), TraceId.current());
    }

    @PostMapping("/generate/{id}")
    @PreAuthorize("@permission.check('dev:codegen:generate')")
    ApiResponse<GenerateResultView> generate(@PathVariable UUID id, @RequestBody CodegenGenerateRequest request) {
        var mode = request == null ? null : request.mode();
        return ApiResponse.ok(codegenService.generate(id, mode), TraceId.current());
    }

    @PostMapping("/download")
    @PreAuthorize("@permission.check('dev:codegen:generate')")
    ApiResponse<CodegenDownloadResponse> download(@RequestBody CodegenDownloadRequest request) {
        var ids = request == null || request.ids() == null ? List.<String>of() : request.ids();
        return ApiResponse.ok(codegenService.downloadBatch(ids), TraceId.current());
    }
}
