package com.somirk.platform.core.monitor;

import com.somirk.platform.core.monitor.model.ApiAccessLogView;
import com.somirk.platform.core.monitor.model.ApiAccessStatisticsView;
import com.somirk.platform.shared.api.PageResult;
import com.somirk.platform.core.monitor.service.ApiAccessMonitorService;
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
    PageResult<ApiAccessLogView> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String apiPath,
            @RequestParam(required = false) String method,
            @RequestParam(required = false) Integer success,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        return 
                apiAccessMonitorService.page(page, pageSize, apiPath, method, success, startTime, endTime);
    }

    @GetMapping("/statistics")
    @PreAuthorize("@permission.check('monitor:api:view')")
    ApiAccessStatisticsView statistics(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return apiAccessMonitorService.statistics(startDate, endDate);
    }
}
