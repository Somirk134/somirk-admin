package com.somirk.platform.core.message.model;

public record ChatSendRequest(String receiverId, String content, Integer msgType) {
}
