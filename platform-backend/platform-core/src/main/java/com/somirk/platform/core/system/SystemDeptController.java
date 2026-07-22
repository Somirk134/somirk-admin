package com.somirk.platform.core.system;

import com.somirk.platform.core.system.entity.SysDept;
import com.somirk.platform.core.system.model.DeptSaveRequest;
import com.somirk.platform.core.system.service.SystemAdminService;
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
@RequestMapping("/api/v1/system/depts")
public class SystemDeptController {
    private final SystemAdminService systemAdminService;

    public SystemDeptController(SystemAdminService systemAdminService) {
        this.systemAdminService = systemAdminService;
    }

    @GetMapping
    @PreAuthorize("@permission.check('system:dept:list')")
    List<SysDept> depts() {
        return systemAdminService.listDepts();
    }

    @PostMapping
    @PreAuthorize("@permission.check('system:dept:add')")
    UUID createDept(@Valid @RequestBody DeptSaveRequest request) {
        return systemAdminService.createDept(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('system:dept:edit')")
    void updateDept(@PathVariable UUID id, @Valid @RequestBody DeptSaveRequest request) {
        systemAdminService.updateDept(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('system:dept:delete')")
    void deleteDept(@PathVariable UUID id) {
        systemAdminService.deleteDept(id);
    }
}
