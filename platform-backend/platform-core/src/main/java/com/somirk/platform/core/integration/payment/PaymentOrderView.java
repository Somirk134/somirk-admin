package com.somirk.platform.core.integration.payment;

public record PaymentOrderView(
        String orderNo,
        String channel,
        int amountFen,
        String subject,
        String status,
        String providerTradeNo) {
}
