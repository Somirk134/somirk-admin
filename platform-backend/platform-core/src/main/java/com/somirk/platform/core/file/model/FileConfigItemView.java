package com.somirk.platform.core.file.model;

public record FileConfigItemView(
        String id,
        String name,
        String storageType,
        boolean master,
        String endpoint,
        String bucket,
        String accessKey,
        String secretKey,
        String region,
        String domain,
        String remark) {
}
