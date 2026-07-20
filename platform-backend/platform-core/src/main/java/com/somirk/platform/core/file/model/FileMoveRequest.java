package com.somirk.platform.core.file.model;

import java.util.List;

public record FileMoveRequest(List<String> ids, String groupId) {
}
