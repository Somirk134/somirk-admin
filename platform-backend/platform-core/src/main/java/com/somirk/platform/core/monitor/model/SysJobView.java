package com.somirk.platform.core.monitor.model;

public record SysJobView(
        String id,
        String jobName,
        String jobGroup,
        String invokeTarget,
        String cronExpression,
        int misfirePolicy,
        int concurrent,
        int status,
        String remark,
        String createTime) {
}
