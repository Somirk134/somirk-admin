package com.somirk.platform.core.monitor.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;

import java.time.Instant;
import java.util.UUID;

@Table("sys_api_access_log")
public class SysApiAccessLog {
    @Id
    private UUID id;
    private String apiPath;
    private String method;
    private int statusCode;
    private int success;
    private int costTime;
    private String ip;
    private String userId;
    private Instant startTime;
    private Instant endTime;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getApiPath() { return apiPath; }
    public void setApiPath(String apiPath) { this.apiPath = apiPath; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public int getStatusCode() { return statusCode; }
    public void setStatusCode(int statusCode) { this.statusCode = statusCode; }
    public int getSuccess() { return success; }
    public void setSuccess(int success) { this.success = success; }
    public int getCostTime() { return costTime; }
    public void setCostTime(int costTime) { this.costTime = costTime; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public Instant getStartTime() { return startTime; }
    public void setStartTime(Instant startTime) { this.startTime = startTime; }
    public Instant getEndTime() { return endTime; }
    public void setEndTime(Instant endTime) { this.endTime = endTime; }
}
