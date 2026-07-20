package com.somirk.platform.core.monitor.model;

public record JobSaveRequest(
        String jobName,
        String jobGroup,
        String invokeTarget,
        String cronExpression,
        Integer misfirePolicy,
        Integer concurrent,
        Integer status,
        String remark) {
}
