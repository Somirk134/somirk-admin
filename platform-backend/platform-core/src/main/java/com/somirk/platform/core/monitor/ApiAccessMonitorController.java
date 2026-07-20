package com.somirk.platform.core.monitor;

import com.somirk.platform.core.monitor.model.ApiAccessLogView;
import com.somirk.platform.core.monitor.model.ApiAccessStatisticsView;
import com.somirk.platform.core.monitor.model.MonitorPageResult;
import com.somirk.platform.core.monitor.service.ApiAccessMonitorService;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/monitor/api-access")
public class ApiAccessMonitorController {
    private final ApiAccessMonitorService apiAccessMonitorService;

    public ApiAccessMonitorController(ApiAccessMonitorService apiAccessMonitorService) {
        this.apiAccessMonitorService = apiAccessMonitorService;
    }

    @GetMapping("/page")
    @PreAuthorize("@permission.check('monitor:api:view')")
    ApiResponse<MonitorPageResult<ApiAccessLogView>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String apiPath,
            @RequestParam(required = false) String method,
            @RequestParam(required = false) Integer success,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        return ApiResponse.ok(
                apiAccessMonitorService.page(page, pageSize, apiPath, method, success, startTime, endTime),
                TraceId.current());
    }

    @GetMapping("/statistics")
    @PreAuthorize("@permission.check('monitor:api:view')")
    ApiResponse<ApiAccessStatisticsView> statistics(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return ApiResponse.ok(apiAccessMonitorService.statistics(startDate, endDate), TraceId.current());
    }
}
