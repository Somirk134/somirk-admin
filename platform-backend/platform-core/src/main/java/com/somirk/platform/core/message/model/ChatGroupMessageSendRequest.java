package com.somirk.platform.core.message.model;

import jakarta.validation.constraints.NotBlank;

public record ChatGroupMessageSendRequest(
        @NotBlank(message = "消息内容不能为空")
        String content,
        Integer msgType) {
}
