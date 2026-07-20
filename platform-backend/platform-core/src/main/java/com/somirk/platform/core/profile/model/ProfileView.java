package com.somirk.platform.core.profile.model;

public record ProfileView(
        String id,
        String username,
        String displayName,
        String email,
        String phone,
        String avatar) {
}
