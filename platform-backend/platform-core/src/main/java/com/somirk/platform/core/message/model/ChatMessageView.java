package com.somirk.platform.core.message.model;

public record ChatMessageView(
        String id,
        String senderId,
        String senderName,
        String senderAvatar,
        String receiverId,
        String content,
        int msgType,
        String sendTime) {
}
