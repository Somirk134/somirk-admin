package com.somirk.platform.core.integration.payment;

import jakarta.validation.constraints.NotBlank;

public record PaymentTestRequest(@NotBlank(message = "支付类型不能为空") String type) {
}

