package com.somirk.platform.core.configgroup.model;

import jakarta.validation.constraints.NotBlank;

public record PaymentTestRequest(@NotBlank(message = "支付类型不能为空") String type) {
}

