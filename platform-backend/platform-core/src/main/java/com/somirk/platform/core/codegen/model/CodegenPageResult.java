package com.somirk.platform.core.codegen.model;

import java.util.List;

public record CodegenPageResult<T>(List<T> records, long total) {
}
