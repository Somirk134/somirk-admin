package com.somirk.platform.shared.api;

/**
 * 成功响应快捷工厂，自动填充 traceId。
 */
public final class ApiResponses {
    private ApiResponses() {
    }

    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.ok(data, TraceId.current());
    }
}
