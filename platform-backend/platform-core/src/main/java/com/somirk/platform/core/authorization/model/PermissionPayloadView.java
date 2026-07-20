package com.somirk.platform.core.authorization.model;

import java.util.List;

public record PermissionPayloadView(List<String> permissions, List<PermissionGrant> grants) {
}
