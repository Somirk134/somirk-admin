package com.somirk.platform.core.system.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.system.entity.SysLoginLog;
import com.somirk.platform.core.system.entity.SysOperLog;
import com.somirk.platform.core.system.mapper.SysLoginLogMapper;
import com.somirk.platform.core.system.mapper.SysOperLogMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class LogRecordService {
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
        row.setAction(action);
        row.setRequestMethod(requestMethod);
        row.setRequestUri(requestUri);
        row.setIp(ip);
        row.setStatus(success ? "SUCCESS" : "FAIL");
        row.setErrorMsg(errorMsg);
        row.setDurationMs(durationMs);
        operLogMapper.insert(row);
    }

    public void recordLogin(String username, String ip, boolean success, String message) {
        var row = new SysLoginLog();
        row.setId(UUID.randomUUID());
        row.setUsername(username == null ? "" : username);
        row.setIp(ip);
        row.setStatus(success ? "SUCCESS" : "FAIL");
        row.setMessage(message);
        loginLogMapper.insert(row);
    }

    public List<SysOperLog> listOperLogs() {
        return operLogMapper.selectListByQuery(QueryWrapper.create().orderBy("created_at", false).limit(200));
    }

    public List<SysLoginLog> listLoginLogs() {
        return loginLogMapper.selectListByQuery(QueryWrapper.create().orderBy("created_at", false).limit(200));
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
}
