package com.somirk.platform.core.system.model;

import java.util.UUID;

public record DeptSaveRequest(UUID parentId, String name, int sort, String status) {
}
