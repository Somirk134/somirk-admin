package com.somirk.platform.core.system.support;

import com.somirk.platform.core.system.service.LogRecordService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class LoginLogRecordAsyncService {
    private final LogRecordService logRecordService;

    public LoginLogRecordAsyncService(LogRecordService logRecordService) {
        this.logRecordService = logRecordService;
    }

    @Async("loginLogRecordExecutor")
    public void recordLoginAsync(
            String username,
            String ip,
            boolean success,
            String message,
            String loginLocation,
            String browser,
            String os) {
        logRecordService.recordLogin(username, ip, success, message, loginLocation, browser, os);
    }
}
