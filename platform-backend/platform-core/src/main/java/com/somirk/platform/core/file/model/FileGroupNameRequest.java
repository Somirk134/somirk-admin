package com.somirk.platform.core.file.model;

import jakarta.validation.constraints.NotBlank;

public record FileGroupNameRequest(@NotBlank(message = "分组名称不能为空") String name) {
}

