package com.somirk.platform.core.system;

import com.somirk.platform.core.system.model.RoleSaveRequest;
import com.somirk.platform.core.system.model.SystemRoleView;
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
@RequestMapping("/api/v1/system")
public class SystemRoleController {
    private final SystemAdminService systemAdminService;

    public SystemRoleController(SystemAdminService systemAdminService) {
        this.systemAdminService = systemAdminService;
    }

    @GetMapping("/roles")
    @PreAuthorize("@permission.check('system:role:list')")
    List<SystemRoleView> roles() {
        return systemAdminService.listRoles();
    }

    @GetMapping("/permissions")
    @PreAuthorize("@permission.check('system:role:list')")
    List<String> permissions() {
        return systemAdminService.listPermissionOptions();
    }

    @PostMapping("/roles")
    @PreAuthorize("@permission.check('system:role:add')")
    String createRole(@Valid @RequestBody RoleSaveRequest request) {
        return systemAdminService.createRole(request).toString();
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("@permission.check('system:role:edit')")
    void updateRole(@PathVariable UUID id, @Valid @RequestBody RoleSaveRequest request) {
        systemAdminService.updateRole(id, request);
    }

    @DeleteMapping("/roles/{id}")
    @PreAuthorize("@permission.check('system:role:delete')")
    void deleteRole(@PathVariable UUID id) {
        systemAdminService.deleteRole(id);
    }
}
