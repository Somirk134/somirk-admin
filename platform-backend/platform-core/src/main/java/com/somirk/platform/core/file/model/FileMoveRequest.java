package com.somirk.platform.core.file.model;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record FileMoveRequest(@NotEmpty(message = "文件 ID 列表不能为空") List<String> ids, String groupId) {
}

