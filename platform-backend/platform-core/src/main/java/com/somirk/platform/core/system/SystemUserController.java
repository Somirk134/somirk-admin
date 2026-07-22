package com.somirk.platform.core.system;

import com.somirk.platform.core.system.model.SystemUserView;
import com.somirk.platform.core.system.model.UserSaveRequest;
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
@RequestMapping("/api/v1/system/users")
public class SystemUserController {
    private final SystemAdminService systemAdminService;

    public SystemUserController(SystemAdminService systemAdminService) {
        this.systemAdminService = systemAdminService;
    }

    @GetMapping
    @PreAuthorize("@permission.check('system:user:list')")
    List<SystemUserView> users() {
        return systemAdminService.listUsers();
    }

    @PostMapping
    @PreAuthorize("@permission.check('system:user:add')")
    String createUser(@Valid @RequestBody UserSaveRequest request) {
        return systemAdminService.createUser(request).toString();
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('system:user:edit')")
    void updateUser(@PathVariable UUID id, @Valid @RequestBody UserSaveRequest request) {
        systemAdminService.updateUser(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('system:user:delete')")
    void deleteUser(@PathVariable UUID id) {
        systemAdminService.deleteUser(id);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("@permission.check('system:user:edit')")
    void approveUser(@PathVariable UUID id) {
        systemAdminService.approveUser(id);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("@permission.check('system:user:edit')")
    void rejectUser(@PathVariable UUID id) {
        systemAdminService.rejectUser(id);
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("@permission.check('system:user:edit')")
    void resetUserPassword(@PathVariable UUID id) {
        systemAdminService.resetUserPassword(id);
    }

    @PostMapping("/{id}/quit")
    @PreAuthorize("@permission.check('system:user:edit')")
    void toggleUserQuit(@PathVariable UUID id) {
        systemAdminService.toggleUserQuit(id);
    }
}
