package com.somirk.platform.core.file;

import com.somirk.platform.core.file.model.FileConfigItemView;
import com.somirk.platform.core.file.model.FileConfigTestView;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/file-configs")
public class FileConfigController {
    private final FileConfigService fileConfigService;

    public FileConfigController(FileConfigService fileConfigService) {
        this.fileConfigService = fileConfigService;
    }

    @GetMapping
    @PreAuthorize("@permission.check('system:fileconfig:list')")
    ApiResponse<List<FileConfigItemView>> list() {
        return ApiResponse.ok(fileConfigService.list(), TraceId.current());
    }

    @PostMapping
    @PreAuthorize("@permission.check('system:fileconfig:edit')")
    ApiResponse<String> create(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(fileConfigService.create(body), TraceId.current());
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('system:fileconfig:edit')")
    ApiResponse<Void> update(@PathVariable UUID id, @RequestBody Map<String, Object> body) {
        fileConfigService.update(id, body);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('system:fileconfig:edit')")
    ApiResponse<Void> remove(@PathVariable UUID id) {
        fileConfigService.remove(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/{id}/master")
    @PreAuthorize("@permission.check('system:fileconfig:edit')")
    ApiResponse<Void> setMaster(@PathVariable UUID id) {
        fileConfigService.setMaster(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/{id}/test")
    @PreAuthorize("@permission.check('system:fileconfig:list')")
    ApiResponse<FileConfigTestView> test(@PathVariable UUID id) {
        return ApiResponse.ok(fileConfigService.test(id), TraceId.current());
    }
}
