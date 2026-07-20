package com.somirk.platform.core.file.model;

import java.util.List;

public record FilePageResult(List<FileItemView> records, long total) {
}
