package com.somirk.platform.core.message.model;

public record ChatGroupView(
        String id,
        String name,
        String ownerId,
        String ownerName,
        Integer memberCount,
        String lastMessage,
        String lastMessageTime) {
}
