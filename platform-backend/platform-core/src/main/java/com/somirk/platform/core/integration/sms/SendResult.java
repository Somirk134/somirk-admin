package com.somirk.platform.core.integration.sms;

public record SendResult(boolean success, String provider, String message, String requestId) {
}
