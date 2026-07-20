package com.somirk.platform.core.monitor.model;

public record LoginLogItemView(
        String id,
        String username,
        String operIp,
        String loginLocation,
        String browser,
        String os,
        int status,
        String msg,
        String loginTime) {
}
