package com.somirk.platform.core.system.model;

import java.util.List;
import java.util.UUID;

public record RoleSaveRequest(String code, String name, List<String> permissionCodes) {
    public RoleSaveRequest {
        permissionCodes = permissionCodes == null ? List.of() : permissionCodes;
    }
}
