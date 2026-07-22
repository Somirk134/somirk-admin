package com.somirk.platform.core.codegen.model;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CodegenDownloadRequest(@NotEmpty(message = "请至少选择一个生成任务") List<String> ids) {
}

