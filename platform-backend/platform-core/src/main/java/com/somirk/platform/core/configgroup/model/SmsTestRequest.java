package com.somirk.platform.core.configgroup.model;

import jakarta.validation.constraints.NotBlank;

public record SmsTestRequest(@NotBlank(message = "手机号不能为空") String phone) {
}

