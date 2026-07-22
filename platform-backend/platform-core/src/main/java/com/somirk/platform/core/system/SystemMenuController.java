package com.somirk.platform.core.system;

import com.somirk.platform.core.navigation.model.NavigationItem;
import com.somirk.platform.core.system.model.MenuSaveRequest;
import com.somirk.platform.core.system.service.SystemAdminService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/system/menus")
public class SystemMenuController {
    private final SystemAdminService systemAdminService;

    public SystemMenuController(SystemAdminService systemAdminService) {
        this.systemAdminService = systemAdminService;
    }

    @GetMapping
    @PreAuthorize("@permission.check('system:menu:list')")
    List<NavigationItem> menus() {
        return systemAdminService.listMenus();
    }

    @PostMapping
    @PreAuthorize("@permission.any('system:menu:add', 'system:menu:edit')")
    void saveMenu(@Valid @RequestBody MenuSaveRequest request) {
        systemAdminService.saveMenu(request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('system:menu:delete')")
    void deleteMenu(@PathVariable String id) {
        systemAdminService.deleteMenu(id);
    }
}
