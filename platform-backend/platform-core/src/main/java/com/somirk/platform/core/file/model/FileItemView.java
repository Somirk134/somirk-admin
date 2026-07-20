package com.somirk.platform.core.file.model;

public record FileItemView(
        String id,
        String name,
        String url,
        long size,
        String storageType,
        String createdAt,
        String groupId,
        String mimeType) {
}
