package com.somirk.platform.core.monitor;

import com.somirk.platform.core.monitor.model.MonitorPageResult;
import com.somirk.platform.core.monitor.model.ServerManagerSaveRequest;
import com.somirk.platform.core.monitor.model.ServerManagerView;
import com.somirk.platform.core.monitor.model.ServerTestConnectionRequest;
import com.somirk.platform.core.monitor.service.ServerManagerService;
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
    ApiResponse<MonitorPageResult<ServerManagerView>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "100") int pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(serverManagerService.page(page, pageSize, name, status), TraceId.current());
    }

    @GetMapping("/all")
    @PreAuthorize("@permission.check('monitor:server-manager:list')")
    ApiResponse<List<ServerManagerView>> all() {
        return ApiResponse.ok(serverManagerService.listEnabled(), TraceId.current());
    }

    @GetMapping("/{id}")
    @PreAuthorize("@permission.check('monitor:server-manager:list')")
    ApiResponse<ServerManagerView> get(@PathVariable String id) {
        return ApiResponse.ok(serverManagerService.get(id), TraceId.current());
    }

    @PostMapping
    @PreAuthorize("@permission.check('monitor:server-manager:add')")
    ApiResponse<String> create(@RequestBody ServerManagerSaveRequest body) {
        return ApiResponse.ok(serverManagerService.create(body), TraceId.current());
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permission.check('monitor:server-manager:edit')")
    ApiResponse<Void> update(@PathVariable String id, @RequestBody ServerManagerSaveRequest body) {
        serverManagerService.update(id, body);
        return ApiResponse.ok(null, TraceId.current());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permission.check('monitor:server-manager:delete')")
    ApiResponse<Void> delete(@PathVariable String id) {
        serverManagerService.delete(id);
        return ApiResponse.ok(null, TraceId.current());
    }

    @PostMapping("/test/{id}")
    @PreAuthorize("@permission.check('monitor:server-manager:test')")
    ApiResponse<Boolean> testById(@PathVariable String id) {
        return ApiResponse.ok(serverManagerService.testById(id), TraceId.current());
    }

    @PostMapping("/test")
    @PreAuthorize("@permission.check('monitor:server-manager:test')")
    ApiResponse<Boolean> testByParams(@RequestBody ServerTestConnectionRequest body) {
        return ApiResponse.ok(serverManagerService.testByParams(body), TraceId.current());
    }
}
