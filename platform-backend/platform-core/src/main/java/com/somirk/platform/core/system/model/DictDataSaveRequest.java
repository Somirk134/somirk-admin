package com.somirk.platform.core.system.model;

import jakarta.validation.constraints.NotBlank;

public record DictDataSaveRequest(
        @NotBlank(message = "字典类型编码不能为空")
        String typeCode,
        @NotBlank(message = "字典标签不能为空")
        String label,
        @NotBlank(message = "字典值不能为空")
        String value,
        int sort,
        String status,
        String remark) {
}
