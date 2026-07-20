package com.somirk.platform.core.system.model;

import java.util.List;

public record RoleSaveRequest(
        String code,
        String name,
        String dataScope,
        Integer sort,
        String status,
        String remark,
        List<String> permissionCodes) {
    public RoleSaveRequest {
        permissionCodes = permissionCodes == null ? List.of() : permissionCodes;
    }
}
