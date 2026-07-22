package com.somirk.platform.core.file.model;

public record FileConfigSaveRequest(
        String name,
        String storageType,
        String endpoint,
        String bucket,
        String accessKey,
        String secretKey,
        String region,
        String domain,
        String remark) {
}
