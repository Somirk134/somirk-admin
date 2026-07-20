package com.somirk.platform.core.message.model;

import java.util.List;

public record SysNoticeView(
        String id,
        String title,
        String content,
        int noticeType,
        List<String> channels,
        Integer targetType,
        List<String> targetIds,
        int status,
        String createName,
        String createTime) {
}
