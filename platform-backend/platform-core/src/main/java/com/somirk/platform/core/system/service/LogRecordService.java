package com.somirk.platform.core.system.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.monitor.support.MonitorSupport;
import com.somirk.platform.core.system.entity.SysLoginLog;
import com.somirk.platform.core.system.entity.SysOperLog;
import com.somirk.platform.core.system.mapper.SysLoginLogMapper;
import com.somirk.platform.core.system.mapper.SysOperLogMapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LogRecordService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final SysOperLogMapper operLogMapper;
    private final SysLoginLogMapper loginLogMapper;

    public LogRecordService(SysOperLogMapper operLogMapper, SysLoginLogMapper loginLogMapper) {
        this.operLogMapper = operLogMapper;
        this.loginLogMapper = loginLogMapper;
    }

    public void recordOper(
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
        var row = new SysOperLog();
        row.setId(UUID.randomUUID());
        row.setUserId(userId);
        row.setUsername(username);
        row.setModule(module);
        row.setBusinessType(MonitorSupport.inferBusinessType(requestMethod));
        row.setAction(action);
        row.setRequestMethod(requestMethod);
        row.setRequestUri(requestUri);
        row.setJavaMethod(action);
        row.setOperParam("{}");
        row.setJsonResult("{}");
        row.setIp(ip);
        row.setStatus(success ? "SUCCESS" : "FAIL");
        row.setErrorMsg(errorMsg);
        row.setDurationMs(durationMs);
        row.setCreatedAt(Instant.now());
        operLogMapper.insert(row);
    }

    public void recordLogin(String username, String ip, boolean success, String message) {
        recordLogin(username, ip, success, message, MonitorSupport.resolveLoginLocation(ip), "Unknown", "Unknown");
    }

    public void recordLogin(
            String username,
            String ip,
            boolean success,
            String message,
            String loginLocation,
            String browser,
            String os) {
        var row = new SysLoginLog();
        row.setId(UUID.randomUUID());
        row.setUsername(username == null ? "" : username);
        row.setIp(ip);
        row.setLoginLocation(loginLocation);
        row.setBrowser(browser);
        row.setOs(os);
        row.setStatus(success ? "SUCCESS" : "FAIL");
        row.setMessage(message);
        row.setCreatedAt(Instant.now());
        loginLogMapper.insert(row);
    }

    public List<Map<String, Object>> listOperLogs() {
        return operLogMapper.selectListByQuery(QueryWrapper.create().orderBy("created_at", false).limit(200))
                .stream()
                .map(this::toOperLogMap)
                .toList();
    }

    public List<Map<String, Object>> listLoginLogs() {
        return loginLogMapper.selectListByQuery(QueryWrapper.create().orderBy("created_at", false).limit(200))
                .stream()
                .map(this::toLoginLogMap)
                .toList();
    }

    public int countTodaySuccessLogins() {
        var count = loginLogMapper.selectCountByQuery(QueryWrapper.create()
                .where("status = ?", "SUCCESS")
                .and("created_at >= CURRENT_DATE"));
        return (int) count;
    }

    public List<SysLoginLog> listRecentLoginLogs(int limit) {
        return loginLogMapper.selectListByQuery(
                QueryWrapper.create().orderBy("created_at", false).limit(limit));
    }

    private Map<String, Object> toOperLogMap(SysOperLog row) {
        var map = new LinkedHashMap<String, Object>();
        map.put("id", row.getId() == null ? null : row.getId().toString());
        map.put("userId", row.getUserId() == null ? null : row.getUserId().toString());
        map.put("username", row.getUsername());
        map.put("module", row.getModule());
        map.put("action", row.getAction());
        map.put("requestMethod", row.getRequestMethod());
        map.put("requestUri", row.getRequestUri());
        map.put("ip", row.getIp());
        map.put("status", row.getStatus());
        map.put("errorMsg", row.getErrorMsg());
        map.put("durationMs", row.getDurationMs());
        map.put("createdAt", formatDateTime(row.getCreatedAt()));
        return map;
    }

    private Map<String, Object> toLoginLogMap(SysLoginLog row) {
        var map = new LinkedHashMap<String, Object>();
        map.put("id", row.getId() == null ? null : row.getId().toString());
        map.put("username", row.getUsername());
        map.put("ip", row.getIp());
        map.put("status", row.getStatus());
        map.put("message", row.getMessage());
        map.put("createdAt", formatDateTime(row.getCreatedAt()));
        return map;
    }

    private String formatDateTime(Instant value) {
        if (value == null) {
            return null;
        }
        return DATE_TIME.withZone(ZONE).format(value);
    }
}
