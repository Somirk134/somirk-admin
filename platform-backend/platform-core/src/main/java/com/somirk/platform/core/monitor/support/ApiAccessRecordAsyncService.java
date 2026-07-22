package com.somirk.platform.core.monitor.support;

import com.somirk.platform.core.monitor.service.ApiAccessMonitorService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class ApiAccessRecordAsyncService {
    private final ApiAccessMonitorService apiAccessMonitorService;

    public ApiAccessRecordAsyncService(ApiAccessMonitorService apiAccessMonitorService) {
        this.apiAccessMonitorService = apiAccessMonitorService;
    }

    @Async("apiAccessRecordExecutor")
    public void recordAsync(
            String apiPath,
            String method,
            int statusCode,
            int success,
            int costTime,
            String ip,
            String userId,
            Instant startTime,
            Instant endTime) {
        apiAccessMonitorService.record(apiPath, method, statusCode, success, costTime, ip, userId, startTime, endTime);
    }
}
