package com.somirk.platform.core.message.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;

import java.time.Instant;
import java.util.UUID;

@Table("sys_notice_send_log")
public class SysNoticeSendLog {
    @Id
    private UUID id;
    private UUID noticeId;
    private String channel;
    private int status;
    private int targetCount;
    private int successCount;
    private String errorMsg;
    private Instant sendTime;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getNoticeId() { return noticeId; }
    public void setNoticeId(UUID noticeId) { this.noticeId = noticeId; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public int getTargetCount() { return targetCount; }
    public void setTargetCount(int targetCount) { this.targetCount = targetCount; }
    public int getSuccessCount() { return successCount; }
    public void setSuccessCount(int successCount) { this.successCount = successCount; }
    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
    public Instant getSendTime() { return sendTime; }
    public void setSendTime(Instant sendTime) { this.sendTime = sendTime; }
}
