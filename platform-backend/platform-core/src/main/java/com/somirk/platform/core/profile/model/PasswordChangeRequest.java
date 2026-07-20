package com.somirk.platform.core.profile.model;

public record PasswordChangeRequest(String oldPassword, String newPassword) {
}
