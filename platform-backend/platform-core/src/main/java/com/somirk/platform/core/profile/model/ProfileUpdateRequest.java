package com.somirk.platform.core.profile.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
        @Size(max = 64, message = "显示名称长度不能超过64")
        String displayName,
        @Email(message = "邮箱格式不正确")
        String email,
        @Size(max = 32, message = "手机号长度不能超过32")
        String phone,
        @Size(max = 512, message = "头像地址长度不能超过512")
        String avatar) {
}

