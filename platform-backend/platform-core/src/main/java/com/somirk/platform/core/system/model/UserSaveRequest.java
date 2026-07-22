package com.somirk.platform.core.system.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record UserSaveRequest(
        @NotBlank(message = "用户名不能为空")
        @Size(max = 64, message = "用户名长度不能超过64")
        String username,
        @Size(min = 6, max = 64, message = "密码长度需在6到64之间")
        String password,
        @NotBlank(message = "显示名称不能为空")
        String displayName,
        @Email(message = "邮箱格式不正确")
        String email,
        String phone,
        Integer gender,
        String status,
        UUID deptId,
        List<UUID> roleIds) {
}
