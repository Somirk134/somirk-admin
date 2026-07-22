package com.somirk.platform.core.message.model;

import jakarta.validation.constraints.NotBlank;

public record ChatSendRequest(
        @NotBlank(message = "接收人不能为空")
        String receiverId,
        @NotBlank(message = "消息内容不能为空")
        String content,
        Integer msgType) {
}
