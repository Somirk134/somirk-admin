package com.somirk.platform.core.authorization.event;

import java.time.Instant;
import java.util.UUID;

/** 权限变更事件，用于未来刷新 Session 权限与 Navigation 缓存。 */
public record PermissionChangedEvent(UUID userId, UUID tenantId, Instant occurredAt) {
    public PermissionChangedEvent(UUID userId, UUID tenantId) {
        this(userId, tenantId, Instant.now());
    }
}
