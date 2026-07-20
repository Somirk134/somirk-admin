package com.somirk.platform.core.file.model;

import java.util.List;

public record FileGroupListResult(List<FileGroupItemView> groups, long ungroupedCount) {
}
