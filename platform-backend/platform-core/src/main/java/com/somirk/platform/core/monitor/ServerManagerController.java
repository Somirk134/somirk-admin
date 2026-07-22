package com.somirk.platform.core.monitor;

import com.somirk.platform.shared.api.PageResult;
import com.somirk.platform.core.monitor.model.ServerManagerSaveRequest;
import com.somirk.platform.core.monitor.model.ServerManagerView;
import com.somirk.platform.core.monitor.model.ServerTestConnectionRequest;
import com.somirk.platform.core.monitor.service.ServerManagerService;
import jakarta.validation.Valid;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/monitor/server-manager")
public class ServerManagerController {
    private final ServerManagerService serverManagerService;

    public ServerManagerController(ServerManagerService serverManagerService) {
        this.serverManagerService = serverManagerService;
    }

    @GetMapping("/page")
    @PreAuthorize("@permission.check('monitor:server-manager:list')")
    PageResult<ServerManagerView> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer status) {
        return serverManagerService.page(page, pageSize, name, status);
    }

    @GetMapping("/all")
    @PreAuthorize("@permission.check('monitor:server-manager:list')")
    List<ServerManagerView> all() {
        return serverManagerService.listEnabled();
    }

    @GetMapping("/{id}")
    @PreAuthorize("@permission.check('monitor:server-manager:list')")
    ServerManagerView get(@PathVariable String id) {
        return serverManagerService.get(id);
    }

    @PostMapping
    @PreAuthorize("@permission.check('monitor:server-manager:add')")
    String create(@Valid @RequestBody ServerManagerSaveRequest body) {
        return serverManagerService.create(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('monitor:server-manager:edit')")
    void update(@PathVariable String id, @Valid @RequestBody ServerManagerSaveRequest body) {
        serverManagerService.update(id, body);
        
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('monitor:server-manager:delete')")
    void delete(@PathVariable String id) {
        serverManagerService.delete(id);
        
    }

    @PostMapping("/test/{id}")
    @PreAuthorize("@permission.check('monitor:server-manager:test')")
    Boolean testById(@PathVariable String id) {
        return serverManagerService.testById(id);
    }

    @PostMapping("/test")
    @PreAuthorize("@permission.check('monitor:server-manager:test')")
    Boolean testByParams(@Valid @RequestBody ServerTestConnectionRequest body) {
        return serverManagerService.testByParams(body);
    }
}
