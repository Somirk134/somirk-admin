package com.somirk.platform.core.file;

import com.somirk.platform.core.file.model.FileGroupListResult;
import com.somirk.platform.core.file.model.FileGroupNameRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/file-groups")
public class FileGroupController {
    private final FileGroupService fileGroupService;

    public FileGroupController(FileGroupService fileGroupService) {
        this.fileGroupService = fileGroupService;
    }

    @GetMapping
    @PreAuthorize("@permission.check('system:file:list')")
    FileGroupListResult list() {
        return fileGroupService.list();
    }

    @PostMapping
    @PreAuthorize("@permission.check('system:file:upload')")
    String create(@RequestBody FileGroupNameRequest request) {
        return 
                fileGroupService.create(request == null ? null : request.name());
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('system:file:upload')")
    void update(@PathVariable String id, @RequestBody FileGroupNameRequest request) {
        fileGroupService.update(id, request == null ? null : request.name());
        
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('system:file:upload')")
    void remove(@PathVariable String id) {
        fileGroupService.remove(id);
        
    }
}
