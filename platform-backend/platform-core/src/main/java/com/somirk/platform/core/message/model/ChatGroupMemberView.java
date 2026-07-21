package com.somirk.platform.core.message.model;

public record ChatGroupMemberView(
        String userId,
        String username,
        String nickname,
        String avatar,
        int role,
        boolean owner) {
}
