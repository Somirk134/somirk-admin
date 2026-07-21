package com.somirk.platform.core.message.model;

public record ChatUserView(
        String id,
        String username,
        String nickname,
        String avatar,
        String lastMessage,
        String lastMessageTime,
        Boolean isBlocked,
        Boolean online) {
}
