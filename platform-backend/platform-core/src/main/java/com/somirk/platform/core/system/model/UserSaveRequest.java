package com.somirk.platform.core.system.model;

import java.util.List;
import java.util.UUID;

public record UserSaveRequest(
        String username,
        String password,
        String displayName,
        String email,
        String phone,
        Integer gender,
        String status,
        UUID deptId,
        List<UUID> roleIds) {
}
