package com.somirk.platform.core.codegen.model;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record CodegenImportRequest(@NotEmpty(message = "请至少选择一张表") List<String> tables) {
}

