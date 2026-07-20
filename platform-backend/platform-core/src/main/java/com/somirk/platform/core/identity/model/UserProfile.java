package com.somirk.platform.core.identity.model;

import java.util.UUID;

public record UserProfile(UUID id, String username, String displayName, String email, String phone, String avatar) {
}
