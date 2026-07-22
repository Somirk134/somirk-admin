package com.somirk.platform.core.file.storage;

import com.somirk.platform.shared.api.ApiExceptions;
import com.somirk.platform.shared.api.BusinessException;

import com.somirk.platform.core.file.config.FileStorageProperties;
import com.somirk.platform.core.file.entity.SysFileConfig;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class LocalObjectStorage implements ObjectStorage {
    private final Path root;
    private final String domain;

    public LocalObjectStorage(SysFileConfig config, FileStorageProperties properties) {
        String bucket = config.getBucket();
        if (bucket != null && !bucket.isBlank()) {
            this.root = Path.of(bucket);
        } else {
            this.root = Path.of(properties.getUploadDir());
        }
        this.domain = config.getDomain() == null || config.getDomain().isBlank() ? "" : trimSlash(config.getDomain());
    }

    @Override
    public StoredObject put(InputStream data, long size, String contentType, String objectKey) {
        try {
            Path target = root.resolve(objectKey).normalize();
            Files.createDirectories(target.getParent());
            Files.copy(data, target, StandardCopyOption.REPLACE_EXISTING);
            String url = domain.isBlank() ? "/uploads/" + objectKey.replace('\\', '/') : domain + "/" + objectKey;
            return new StoredObject(objectKey, url, size, contentType);
        } catch (Exception e) {
            throw ApiExceptions.conflict("本地存储上传失败：" + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            Files.deleteIfExists(root.resolve(objectKey).normalize());
        } catch (Exception ignored) {
        }
    }

    @Override
    public void testConnection() {
        try {
            Files.createDirectories(root);
            if (!Files.isWritable(root)) {
                throw ApiExceptions.conflict("本地目录不可写：" + root.toAbsolutePath());
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw ApiExceptions.conflict("本地存储不可用：" + e.getMessage(), e);
        }
    }

    private static String trimSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
