package com.somirk.platform.core.auth.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "请输入用户名")
        @Pattern(regexp = "^[a-zA-Z0-9_]{4,20}$", message = "用户名为 4-20 位字母、数字或下划线")
        String username,
        @NotBlank(message = "请输入密码")
        @Size(min = 6, max = 32, message = "密码长度为 6-32 位")
        String password) {
}
