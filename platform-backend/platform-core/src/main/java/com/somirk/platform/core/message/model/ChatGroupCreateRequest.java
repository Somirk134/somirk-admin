package com.somirk.platform.core.message.model;

import java.util.List;

public record ChatGroupCreateRequest(String name, List<String> memberIds) {
}
