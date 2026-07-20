package com.somirk.platform.core.message.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;

import java.time.Instant;
import java.util.UUID;

@Table("sys_notice")
public class SysNotice {
    @Id
    private UUID id;
    private String title;
    private String content;
    private int noticeType;
    private String channels;
    private Integer targetType;
    private String targetIds;
    private int status;
    private String createName;
    private Instant createdAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public int getNoticeType() { return noticeType; }
    public void setNoticeType(int noticeType) { this.noticeType = noticeType; }
    public String getChannels() { return channels; }
    public void setChannels(String channels) { this.channels = channels; }
    public Integer getTargetType() { return targetType; }
    public void setTargetType(Integer targetType) { this.targetType = targetType; }
    public String getTargetIds() { return targetIds; }
    public void setTargetIds(String targetIds) { this.targetIds = targetIds; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public String getCreateName() { return createName; }
    public void setCreateName(String createName) { this.createName = createName; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
