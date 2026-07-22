package com.somirk.platform.core.system.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfigSaveRequest(
        @NotBlank(message = "参数键不能为空")
        @Size(max = 128, message = "参数键长度不能超过128")
        String configKey,
        @NotBlank(message = "参数值不能为空")
        String configValue,
        @NotBlank(message = "参数名称不能为空")
        String name,
        String remark) {
}
