package com.somirk.platform.core.session.model;

public record SessionUserView(
        String id,
        String username,
        String displayName,
        String email,
        String phone,
        String avatar) {
}
