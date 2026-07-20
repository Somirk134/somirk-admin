package com.somirk.platform.core.dashboard;

import com.somirk.platform.core.system.entity.SysLoginLog;
import com.somirk.platform.core.system.service.LogRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {
    private final JdbcTemplate jdbcTemplate;
    private final LogRecordService logRecordService;
    private final OnlineSessionCounter onlineSessionCounter;

    public DashboardService(
            JdbcTemplate jdbcTemplate,
            LogRecordService logRecordService,
            @Autowired(required = false) OnlineSessionCounter onlineSessionCounter) {
        this.jdbcTemplate = jdbcTemplate;
        this.logRecordService = logRecordService;
        this.onlineSessionCounter = onlineSessionCounter;
    }

    public Map<String, Object> stats() {
        var userCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE status = 'ACTIVE'", Integer.class);
        var moduleCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_navigation WHERE type = 'ROUTE' AND visible = 1", Integer.class);
        var todayLoginCount = logRecordService.countTodaySuccessLogins();
        var onlineUserCount = onlineSessionCounter == null ? 1 : onlineSessionCounter.count();
        var recentLogins = logRecordService.listRecentLoginLogs(5);

        var result = new HashMap<String, Object>();
        result.put("userCount", userCount == null ? 0 : userCount);
        result.put("moduleCount", moduleCount == null ? 0 : moduleCount);
        result.put("todayLoginCount", todayLoginCount);
        result.put("onlineUserCount", onlineUserCount);
        result.put("recentLogins", recentLogins.stream().map(this::toLoginSummary).toList());
        return result;
    }

    private Map<String, Object> toLoginSummary(SysLoginLog log) {
        return Map.of(
                "username", log.getUsername() == null ? "" : log.getUsername(),
                "ip", log.getIp() == null ? "" : log.getIp(),
                "status", log.getStatus() == null ? "" : log.getStatus(),
                "createdAt", log.getCreatedAt() == null ? "" : log.getCreatedAt().toString());
    }
}
