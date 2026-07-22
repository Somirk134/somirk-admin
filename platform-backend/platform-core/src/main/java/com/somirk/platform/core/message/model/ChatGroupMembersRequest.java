package com.somirk.platform.core.message.model;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ChatGroupMembersRequest(
        @NotEmpty(message = "成员不能为空")
        List<String> memberIds) {
}
