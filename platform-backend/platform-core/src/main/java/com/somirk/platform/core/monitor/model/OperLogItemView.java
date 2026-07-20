package com.somirk.platform.core.monitor.model;

public record OperLogItemView(
        String id,
        String title,
        int businessType,
        String requestMethod,
        String operName,
        String operIp,
        String operUrl,
        String method,
        String operParam,
        String jsonResult,
        int status,
        String errorMsg,
        long costTime,
        String operTime) {
}
