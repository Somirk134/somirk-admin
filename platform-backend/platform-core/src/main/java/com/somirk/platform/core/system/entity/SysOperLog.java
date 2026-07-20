package com.somirk.platform.core.system.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;
import com.somirk.platform.core.identity.support.UuidTypeHandler;

import java.time.Instant;
import java.util.UUID;

@Table("sys_oper_log")
public class SysOperLog {
    @Id
    @Column(typeHandler = UuidTypeHandler.class)
    private UUID id;
    @Column(typeHandler = UuidTypeHandler.class)
    private UUID userId;
    private String username;
    private String module;
    private int businessType;
    private String action;
    private String requestMethod;
    private String requestUri;
    private String javaMethod;
    private String operParam;
    private String jsonResult;
    private String ip;
    private String status;
    private String errorMsg;
    private long durationMs;
    private Instant createdAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getModule() { return module; }
    public void setModule(String module) { this.module = module; }
    public int getBusinessType() { return businessType; }
    public void setBusinessType(int businessType) { this.businessType = businessType; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getRequestMethod() { return requestMethod; }
    public void setRequestMethod(String requestMethod) { this.requestMethod = requestMethod; }
    public String getRequestUri() { return requestUri; }
    public void setRequestUri(String requestUri) { this.requestUri = requestUri; }
    public String getJavaMethod() { return javaMethod; }
    public void setJavaMethod(String javaMethod) { this.javaMethod = javaMethod; }
    public String getOperParam() { return operParam; }
    public void setOperParam(String operParam) { this.operParam = operParam; }
    public String getJsonResult() { return jsonResult; }
    public void setJsonResult(String jsonResult) { this.jsonResult = jsonResult; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
