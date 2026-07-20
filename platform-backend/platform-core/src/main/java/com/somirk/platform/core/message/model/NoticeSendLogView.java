package com.somirk.platform.core.message.model;

public record NoticeSendLogView(
        String id,
        String noticeId,
        String channel,
        int status,
        int targetCount,
        int successCount,
        String errorMsg,
        String sendTime) {
}
