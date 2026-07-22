package com.somirk.platform.core.file;

import com.somirk.platform.core.file.model.FileConfigItemView;
import com.somirk.platform.core.file.model.FileConfigSaveRequest;
import com.somirk.platform.core.file.model.FileConfigTestView;
import jakarta.validation.Valid;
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
    List<FileConfigItemView> list() {
        return fileConfigService.list();
    }

    @PostMapping
    @PreAuthorize("@permission.check('system:fileconfig:edit')")
    String create(@Valid @RequestBody FileConfigSaveRequest body) {
        return fileConfigService.create(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('system:fileconfig:edit')")
    void update(@PathVariable UUID id, @Valid @RequestBody FileConfigSaveRequest body) {
        fileConfigService.update(id, body);
        
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('system:fileconfig:edit')")
    void remove(@PathVariable UUID id) {
        fileConfigService.remove(id);
        
    }

    @PostMapping("/{id}/master")
    @PreAuthorize("@permission.check('system:fileconfig:edit')")
    void setMaster(@PathVariable UUID id) {
        fileConfigService.setMaster(id);
        
    }

    @PostMapping("/{id}/test")
    @PreAuthorize("@permission.check('system:fileconfig:list')")
    FileConfigTestView test(@PathVariable UUID id) {
        return fileConfigService.test(id);
    }
}
