package com.somirk.platform.core.system.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DictTypeSaveRequest(
        @NotBlank(message = "字典类型编码不能为空")
        @Size(max = 64, message = "字典类型编码长度不能超过64")
        String code,
        @NotBlank(message = "字典类型名称不能为空")
        String name,
        String status,
        String remark) {
}
