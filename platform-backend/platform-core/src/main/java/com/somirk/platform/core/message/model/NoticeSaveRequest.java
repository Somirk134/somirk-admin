package com.somirk.platform.core.message.model;

import java.util.List;

public record NoticeSaveRequest(
        String title,
        String content,
        Integer noticeType,
        List<String> channels,
        Integer targetType,
        List<String> targetIds,
        Integer status) {
}
