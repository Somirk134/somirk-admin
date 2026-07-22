package com.somirk.platform.core.file.model;

import jakarta.validation.constraints.NotBlank;

public record FileRenameRequest(@NotBlank(message = "文件名不能为空") String name) {
}

