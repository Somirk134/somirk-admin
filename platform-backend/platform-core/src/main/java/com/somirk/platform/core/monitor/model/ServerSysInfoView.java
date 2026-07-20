package com.somirk.platform.core.monitor.model;

public record ServerSysInfoView(
        String hostName,
        String hostAddress,
        String osName,
        String osVersion) {
}
