package com.somirk.platform.core.message.model;

import java.util.List;

public record ChatGroupMembersRequest(List<String> memberIds) {
}
