package com.somirk.platform.core.system.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record DeptSaveRequest(
        UUID parentId,
        @NotBlank(message = "部门名称不能为空")
        @Size(max = 64, message = "部门名称长度不能超过64")
        String name,
        int sort,
        String status) {
}
