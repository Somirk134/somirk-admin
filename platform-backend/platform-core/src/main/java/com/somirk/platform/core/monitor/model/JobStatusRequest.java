package com.somirk.platform.core.monitor.model;

import jakarta.validation.constraints.NotNull;

public record JobStatusRequest(@NotNull(message = "状态不能为空") Integer status) {
}

