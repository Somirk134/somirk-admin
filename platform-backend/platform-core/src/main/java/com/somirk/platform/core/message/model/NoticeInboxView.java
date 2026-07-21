package com.somirk.platform.core.message.model;

public record NoticeInboxView(
        String id,
        String noticeId,
        String title,
        String content,
        int noticeType,
        int isRead,
        String createTime,
        String readTime) {
}
