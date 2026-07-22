package com.somirk.platform.core.system.model;

import java.util.List;

public record SystemUserView(
        String id,
        String username,
        String displayName,
        String email,
        String phone,
        int gender,
        String status,
        boolean isQuit,
        String deptId,
        String deptName,
        List<String> roleIds,
        String createdAt) {
}
