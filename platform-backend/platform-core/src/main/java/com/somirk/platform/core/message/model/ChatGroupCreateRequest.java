package com.somirk.platform.core.message.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ChatGroupCreateRequest(
        @NotBlank(message = "群名称不能为空")
        String name,
        @NotEmpty(message = "成员不能为空")
        List<String> memberIds) {
}
