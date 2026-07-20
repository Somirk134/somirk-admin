package com.somirk.platform.core.monitor.model;

public record SysJobLogView(
        String id,
        String jobName,
        String jobGroup,
        String invokeTarget,
        String jobMessage,
        int status,
        String exceptionInfo,
        String startTime,
        String stopTime) {
}
