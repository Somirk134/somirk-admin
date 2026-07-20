package com.somirk.platform.core.auth.model;

public record LoginConfig(
        boolean captchaEnabled,
        String captchaType,
        int maxRetryCount,
        int lockTime,
        boolean rememberMe) {
    public static LoginConfig defaults() {
        return new LoginConfig(true, "image", 5, 30, true);
    }
}
