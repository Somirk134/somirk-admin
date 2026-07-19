package com.somirk.platform.core.authorization.model;

import java.util.UUID;

public record PermissionSubject(UUID userId, UUID tenantId) {
}
