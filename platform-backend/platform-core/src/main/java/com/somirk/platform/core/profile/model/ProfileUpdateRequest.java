package com.somirk.platform.core.profile.model;

public record ProfileUpdateRequest(String displayName, String email, String phone, String avatar) {
}
