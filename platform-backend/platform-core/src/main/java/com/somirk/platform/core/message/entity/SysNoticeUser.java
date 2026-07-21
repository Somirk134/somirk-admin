package com.somirk.platform.core.message.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;

import java.time.Instant;
import java.util.UUID;

@Table("sys_notice_user")
public class SysNoticeUser {
    @Id
    private UUID id;
    private UUID noticeId;
    private UUID userId;
    private int isRead;
    private Instant readTime;
    private Instant createdAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getNoticeId() { return noticeId; }
    public void setNoticeId(UUID noticeId) { this.noticeId = noticeId; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public int getIsRead() { return isRead; }
    public void setIsRead(int isRead) { this.isRead = isRead; }
    public Instant getReadTime() { return readTime; }
    public void setReadTime(Instant readTime) { this.readTime = readTime; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
