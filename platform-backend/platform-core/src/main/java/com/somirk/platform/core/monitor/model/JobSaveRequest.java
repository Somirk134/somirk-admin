package com.somirk.platform.core.monitor.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record JobSaveRequest(
        @NotBlank(message = "任务名称不能为空")
        String jobName,
        String jobGroup,
        @NotBlank(message = "调用目标不能为空")
        String invokeTarget,
        @NotBlank(message = "Cron 表达式不能为空")
        String cronExpression,
        Integer misfirePolicy,
        Integer concurrent,
        @NotNull(message = "状态不能为空")
        Integer status,
        String remark) {
}
