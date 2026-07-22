package com.somirk.platform.core.file.model;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record FileIdsRequest(@NotEmpty(message = "文件 ID 列表不能为空") List<String> ids) {
}

