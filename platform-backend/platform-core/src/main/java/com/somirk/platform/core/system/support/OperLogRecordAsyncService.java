package com.somirk.platform.core.system.support;

import com.somirk.platform.core.system.service.LogRecordService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class OperLogRecordAsyncService {
    private final LogRecordService logRecordService;

    public OperLogRecordAsyncService(LogRecordService logRecordService) {
        this.logRecordService = logRecordService;
    }

    @Async("operLogRecordExecutor")
    public void recordOperAsync(
            UUID userId,
            String username,
            String module,
            String action,
            String requestMethod,
            String requestUri,
            String ip,
            boolean success,
            String errorMsg,
            long durationMs) {
        logRecordService.recordOper(
                userId, username, module, action, requestMethod, requestUri, ip, success, errorMsg, durationMs);
    }
}
