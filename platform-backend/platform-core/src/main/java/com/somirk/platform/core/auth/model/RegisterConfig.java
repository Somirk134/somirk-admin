package com.somirk.platform.core.auth.model;

public record RegisterConfig(boolean enabled, boolean needAudit, String defaultRole) {
    public static RegisterConfig defaults() {
        return new RegisterConfig(true, true, "user");
    }
}
