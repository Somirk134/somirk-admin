package com.somirk.platform.core.message.model;

public record ChatGroupMessageView(
        String id,
        String groupId,
        String senderId,
        String senderName,
        String senderAvatar,
        String content,
        int msgType,
        String sendTime) {
}
