package com.somirk.platform.core.identity.model;

import java.util.UUID;

public record TenantSummary(UUID id, String code, String name) {
}
