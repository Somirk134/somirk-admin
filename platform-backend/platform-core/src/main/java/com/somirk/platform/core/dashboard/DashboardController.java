package com.somirk.platform.core.dashboard;

import com.somirk.platform.core.dashboard.model.DashboardOverviewView;
import com.somirk.platform.core.dashboard.model.DashboardStatsView;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/stats")
    @PreAuthorize("isAuthenticated()")
    ApiResponse<DashboardStatsView> stats() {
        return ApiResponse.ok(dashboardService.stats(), TraceId.current());
    }

    @GetMapping("/overview")
    @PreAuthorize("isAuthenticated()")
    ApiResponse<DashboardOverviewView> overview() {
        return ApiResponse.ok(dashboardService.overview(), TraceId.current());
    }
}
