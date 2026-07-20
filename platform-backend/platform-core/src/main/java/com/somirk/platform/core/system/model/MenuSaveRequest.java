package com.somirk.platform.core.system.model;

public record MenuSaveRequest(
        String id,
        String parentId,
        String name,
        String path,
        String icon,
        String permission,
        String type,
        int sort,
        boolean visible) {
}
