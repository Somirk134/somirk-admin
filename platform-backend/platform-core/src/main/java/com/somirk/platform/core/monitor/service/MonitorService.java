package com.somirk.platform.core.monitor.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.monitor.model.LoginLogItemView;
import com.somirk.platform.core.monitor.model.MonitorPageResult;
import com.somirk.platform.core.monitor.model.OnlineUserView;
import com.somirk.platform.core.monitor.model.OperLogItemView;
import com.somirk.platform.core.monitor.support.MonitorSupport;
import com.somirk.platform.core.system.entity.SysLoginLog;
import com.somirk.platform.core.system.entity.SysOperLog;
import com.somirk.platform.core.system.mapper.SysLoginLogMapper;
import com.somirk.platform.core.system.mapper.SysOperLogMapper;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class MonitorService {
    private final SysOperLogMapper operLogMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final OnlineSessionManager onlineSessionManager;

    public MonitorService(
            SysOperLogMapper operLogMapper,
            SysLoginLogMapper loginLogMapper,
            OnlineSessionManager onlineSessionManager) {
        this.operLogMapper = operLogMapper;
        this.loginLogMapper = loginLogMapper;
        this.onlineSessionManager = onlineSessionManager;
    }

    public MonitorPageResult<OperLogItemView> pageOperLogs(
            int page, int pageSize, String title, String operName, Integer status) {
        var query = QueryWrapper.create().orderBy("created_at", false);
        if (title != null && !title.isBlank()) {
            query.and("module like ?", "%" + title.trim() + "%");
        }
        if (operName != null && !operName.isBlank()) {
            query.and("username like ?", "%" + operName.trim() + "%");
        }
        var dbStatus = MonitorSupport.toDbStatus(status);
        if (dbStatus != null) {
            query.and("status = ?", dbStatus);
        }
        var result = operLogMapper.paginate(Page.of(page, pageSize), query);
        return new MonitorPageResult<>(
                result.getRecords().stream().map(this::toOperLogItem).toList(),
                result.getTotalRow());
    }

    public void cleanOperLogs() {
        operLogMapper.deleteByQuery(QueryWrapper.create());
    }

    public void deleteOperLog(String id) {
        operLogMapper.deleteById(UUID.fromString(id));
    }

    public MonitorPageResult<LoginLogItemView> pageLoginLogs(
            int page, int pageSize, String username, Integer status) {
        var query = QueryWrapper.create().orderBy("created_at", false);
        if (username != null && !username.isBlank()) {
            query.and("username like ?", "%" + username.trim() + "%");
        }
        var dbStatus = MonitorSupport.toDbStatus(status);
        if (dbStatus != null) {
            query.and("status = ?", dbStatus);
        }
        var result = loginLogMapper.paginate(Page.of(page, pageSize), query);
        return new MonitorPageResult<>(
                result.getRecords().stream().map(this::toLoginLogItem).toList(),
                result.getTotalRow());
    }

    public void cleanLoginLogs() {
        loginLogMapper.deleteByQuery(QueryWrapper.create());
    }

    public void deleteLoginLog(String id) {
        loginLogMapper.deleteById(UUID.fromString(id));
    }

    public java.util.List<OnlineUserView> listOnlineUsers() {
        return onlineSessionManager.listOnlineUsers();
    }

    public void kickOnline(String tokenId) {
        onlineSessionManager.kick(tokenId);
    }

    private OperLogItemView toOperLogItem(SysOperLog row) {
        var method = row.getJavaMethod();
        if (method == null || method.isBlank()) {
            method = row.getAction() == null ? "" : row.getAction();
        }
        var operParam = row.getOperParam();
        if (operParam == null || operParam.isBlank()) {
            operParam = "{}";
        }
        var jsonResult = row.getJsonResult();
        if (jsonResult == null || jsonResult.isBlank()) {
            jsonResult = "{}";
        }
        return new OperLogItemView(
                row.getId() == null ? "" : row.getId().toString(),
                row.getModule() == null ? "" : row.getModule(),
                row.getBusinessType(),
                row.getRequestMethod() == null ? "" : row.getRequestMethod(),
                row.getUsername() == null ? "" : row.getUsername(),
                row.getIp() == null ? "" : row.getIp(),
                row.getRequestUri() == null ? "" : row.getRequestUri(),
                method,
                operParam,
                jsonResult,
                MonitorSupport.toMonitorStatus(row.getStatus()),
                row.getErrorMsg(),
                row.getDurationMs(),
                MonitorSupport.formatMonitorDateTime(row.getCreatedAt()));
    }

    private LoginLogItemView toLoginLogItem(SysLoginLog row) {
        return new LoginLogItemView(
                row.getId() == null ? "" : row.getId().toString(),
                row.getUsername() == null ? "" : row.getUsername(),
                row.getIp() == null ? "" : row.getIp(),
                defaultText(row.getLoginLocation(), "未知"),
                defaultText(row.getBrowser(), "Unknown"),
                defaultText(row.getOs(), "Unknown"),
                MonitorSupport.toMonitorStatus(row.getStatus()),
                row.getMessage() == null ? "" : row.getMessage(),
                MonitorSupport.formatMonitorDateTime(row.getCreatedAt()));
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
