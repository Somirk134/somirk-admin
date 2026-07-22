package com.somirk.platform.core.system.model;

import java.util.List;

public record SystemRoleView(
        String id,
        String code,
        String name,
        boolean builtIn,
        int memberCount,
        List<String> permissionCodes,
        String dataScope,
        int sort,
        String status,
        String remark,
        String createdAt) {
}
