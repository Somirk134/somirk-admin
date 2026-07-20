package com.somirk.platform.core.monitor.model;

public record OnlineUserView(
        String tokenId,
        String tokenValue,
        String loginName,
        String deptName,
        String ipaddr,
        String loginLocation,
        String browser,
        String os,
        int status,
        String loginTime,
        String lastAccessTime) {
}
