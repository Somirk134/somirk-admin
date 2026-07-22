package com.somirk.platform.core.system.model;

import jakarta.validation.constraints.NotBlank;

public record MenuSaveRequest(
        String id,
        String parentId,
        @NotBlank(message = "菜单名称不能为空")
        String name,
        String path,
        String icon,
        String permission,
        @NotBlank(message = "菜单类型不能为空")
        String type,
        int sort,
        boolean visible) {
}
