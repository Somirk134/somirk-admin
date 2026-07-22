package com.somirk.platform.core.monitor.model;

public record ApiAccessLogView(
        String id,
        String startTime,
        String endTime,
        String apiPath,
        String method,
        Integer statusCode,
        Integer success,
        Integer costTime,
        String ip,
        String userId) {
}
