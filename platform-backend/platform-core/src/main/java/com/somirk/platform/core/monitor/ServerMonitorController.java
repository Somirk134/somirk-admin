package com.somirk.platform.core.monitor;

import com.somirk.platform.core.monitor.model.ServerInfoView;
import com.somirk.platform.core.monitor.service.ServerMonitorService;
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
    ServerInfoView info() {
        return serverMonitorService.info();
    }
}
