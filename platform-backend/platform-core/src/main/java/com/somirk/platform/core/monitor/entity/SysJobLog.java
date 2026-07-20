package com.somirk.platform.core.monitor.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;

import java.time.Instant;
import java.util.UUID;

@Table("sys_job_log")
public class SysJobLog {
    @Id
    private UUID id;
    private String jobName;
    private String jobGroup;
    private String invokeTarget;
    private String jobMessage;
    private int status;
    private String exceptionInfo;
    private Instant startTime;
    private Instant stopTime;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getJobName() { return jobName; }
    public void setJobName(String jobName) { this.jobName = jobName; }
    public String getJobGroup() { return jobGroup; }
    public void setJobGroup(String jobGroup) { this.jobGroup = jobGroup; }
    public String getInvokeTarget() { return invokeTarget; }
    public void setInvokeTarget(String invokeTarget) { this.invokeTarget = invokeTarget; }
    public String getJobMessage() { return jobMessage; }
    public void setJobMessage(String jobMessage) { this.jobMessage = jobMessage; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public String getExceptionInfo() { return exceptionInfo; }
    public void setExceptionInfo(String exceptionInfo) { this.exceptionInfo = exceptionInfo; }
    public Instant getStartTime() { return startTime; }
    public void setStartTime(Instant startTime) { this.startTime = startTime; }
    public Instant getStopTime() { return stopTime; }
    public void setStopTime(Instant stopTime) { this.stopTime = stopTime; }
}
