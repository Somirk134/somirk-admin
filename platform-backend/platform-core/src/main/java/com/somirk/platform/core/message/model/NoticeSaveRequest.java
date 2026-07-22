package com.somirk.platform.core.message.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record NoticeSaveRequest(
        @NotBlank(message = "标题不能为空")
        String title,
        @NotBlank(message = "内容不能为空")
        String content,
        @NotNull(message = "公告类型不能为空")
        Integer noticeType,
        List<String> channels,
        Integer targetType,
        List<String> targetIds,
        Integer status) {
}
