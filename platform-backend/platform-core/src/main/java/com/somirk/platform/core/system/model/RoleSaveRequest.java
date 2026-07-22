package com.somirk.platform.core.system.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RoleSaveRequest(
        @NotBlank(message = "角色编码不能为空")
        @Size(max = 64, message = "角色编码长度不能超过64")
        String code,
        @NotBlank(message = "角色名称不能为空")
        String name,
        String dataScope,
        Integer sort,
        String status,
        String remark,
        List<String> permissionCodes) {
}
