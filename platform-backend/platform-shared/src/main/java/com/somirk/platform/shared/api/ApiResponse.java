package com.somirk.platform.shared.api;

import java.time.Instant;

/**
 * 成功响应只承载业务数据与链路信息，错误统一交给 RFC 9457 ProblemDetail。
 */
public record ApiResponse<T>(T data, String traceId, Instant timestamp) {
    public static <T> ApiResponse<T> ok(T data, String traceId) {
        return new ApiResponse<>(data, traceId, Instant.now());
    }
}

