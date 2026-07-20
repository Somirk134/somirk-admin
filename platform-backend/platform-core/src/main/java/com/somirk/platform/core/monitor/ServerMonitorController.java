package com.somirk.platform.core.monitor;

import com.somirk.platform.core.monitor.model.ServerInfoView;
import com.somirk.platform.core.monitor.service.ServerMonitorService;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/monitor/server")
public class ServerMonitorController {
    private final ServerMonitorService serverMonitorService;

    public ServerMonitorController(ServerMonitorService serverMonitorService) {
        this.serverMonitorService = serverMonitorService;
    }

    @GetMapping("/info")
    @PreAuthorize("@permission.check('monitor:server:view')")
    ApiResponse<ServerInfoView> info() {
        return ApiResponse.ok(serverMonitorService.info(), TraceId.current());
    }
}
