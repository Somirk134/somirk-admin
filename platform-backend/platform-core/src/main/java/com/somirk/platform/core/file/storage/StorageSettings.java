package com.somirk.platform.core.file.storage;

import com.somirk.platform.shared.api.ApiExceptions;

import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import com.somirk.platform.core.file.config.FileStorageProperties;
import com.somirk.platform.core.file.entity.SysFileConfig;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 系统配置「文件配置」(groupCode=storage) 的运行时视图。
 */
public final class StorageSettings {
    private final String provider;
    private final String domain;
    private final String localPath;
    private final int maxSizeMb;
    private final String allowTypes;
    private final String minioEndpoint;
    private final String minioAccessKey;
    private final String minioSecretKey;
    private final String minioBucket;
    private final String aliyunEndpoint;
    private final String aliyunAccessKey;
    private final String aliyunSecretKey;
    private final String aliyunBucket;
    private final String tencentSecretId;
    private final String tencentSecretKey;
    private final String tencentBucket;
    private final String tencentRegion;
    private final String rustfsEndpoint;
    private final String rustfsAccessKey;
    private final String rustfsSecretKey;
    private final String rustfsBucket;

    private StorageSettings(
            String provider,
            String domain,
            String localPath,
            int maxSizeMb,
            String allowTypes,
            String minioEndpoint,
            String minioAccessKey,
            String minioSecretKey,
            String minioBucket,
            String aliyunEndpoint,
            String aliyunAccessKey,
            String aliyunSecretKey,
            String aliyunBucket,
            String tencentSecretId,
            String tencentSecretKey,
            String tencentBucket,
            String tencentRegion,
            String rustfsEndpoint,
            String rustfsAccessKey,
            String rustfsSecretKey,
            String rustfsBucket) {
        this.provider = provider;
        this.domain = domain;
        this.localPath = localPath;
        this.maxSizeMb = maxSizeMb;
        this.allowTypes = allowTypes;
        this.minioEndpoint = minioEndpoint;
        this.minioAccessKey = minioAccessKey;
        this.minioSecretKey = minioSecretKey;
        this.minioBucket = minioBucket;
        this.aliyunEndpoint = aliyunEndpoint;
        this.aliyunAccessKey = aliyunAccessKey;
        this.aliyunSecretKey = aliyunSecretKey;
        this.aliyunBucket = aliyunBucket;
        this.tencentSecretId = tencentSecretId;
        this.tencentSecretKey = tencentSecretKey;
        this.tencentBucket = tencentBucket;
        this.tencentRegion = tencentRegion;
        this.rustfsEndpoint = rustfsEndpoint;
        this.rustfsAccessKey = rustfsAccessKey;
        this.rustfsSecretKey = rustfsSecretKey;
        this.rustfsBucket = rustfsBucket;
    }

    public static StorageSettings from(ConfigJsonReader reader, FileStorageProperties properties) {
        String fallbackPath = properties == null || properties.getUploadDir() == null || properties.getUploadDir().isBlank()
                ? "./uploads"
                : properties.getUploadDir();
        return new StorageSettings(
                normalize(reader.text("storage", "provider", "local")),
                blankToEmpty(reader.text("storage", "domain", "")),
                reader.text("storage", "localPath", fallbackPath),
                Math.max(1, reader.intVal("storage", "maxSize", 100)),
                blankToEmpty(reader.text("storage", "allowTypes", "")),
                blankToEmpty(reader.text("storage", "minioEndpoint", "")),
                blankToEmpty(reader.text("storage", "minioAccessKey", "")),
                blankToEmpty(reader.text("storage", "minioSecretKey", "")),
                blankToEmpty(reader.text("storage", "minioBucket", "")),
                blankToEmpty(reader.text("storage", "aliyunEndpoint", "")),
                blankToEmpty(reader.text("storage", "aliyunAccessKey", "")),
                blankToEmpty(reader.text("storage", "aliyunSecretKey", "")),
                blankToEmpty(reader.text("storage", "aliyunBucket", "")),
                blankToEmpty(reader.text("storage", "tencentSecretId", "")),
                blankToEmpty(reader.text("storage", "tencentSecretKey", "")),
                blankToEmpty(reader.text("storage", "tencentBucket", "")),
                blankToEmpty(reader.text("storage", "tencentRegion", "")),
                blankToEmpty(reader.text("storage", "rustfsEndpoint", "")),
                blankToEmpty(reader.text("storage", "rustfsAccessKey", "")),
                blankToEmpty(reader.text("storage", "rustfsSecretKey", "")),
                blankToEmpty(reader.text("storage", "rustfsBucket", "")));
    }

    public String provider() {
        return provider;
    }

    public String localPath() {
        return localPath;
    }

    public int maxSizeMb() {
        return maxSizeMb;
    }

    public void validateUpload(String filename, long sizeBytes) {
        long maxBytes = maxSizeMb * 1024L * 1024L;
        if (sizeBytes > maxBytes) {
            throw ApiExceptions.badRequest("文件大小超过限制（最大 " + maxSizeMb + "MB）");
        }
        if (allowTypes == null || allowTypes.isBlank()) {
            return;
        }
        String ext = extensionOf(filename);
        if (ext.isBlank()) {
            throw ApiExceptions.badRequest("不允许上传无扩展名文件");
        }
        Set<String> allowed = Arrays.stream(allowTypes.split("[,;\\s]+"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> s.startsWith(".") ? s.substring(1) : s)
                .map(s -> s.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        if (!allowed.isEmpty() && !allowed.contains(ext)) {
            throw ApiExceptions.badRequest("不允许的文件类型：" + ext + "（允许：" + allowTypes + "）");
        }
    }

    /** 映射为现有 ObjectStorage 实现可识别的配置行 */
    public SysFileConfig toFileConfig() {
        var row = new SysFileConfig();
        row.setName("system-storage");
        row.setStorageType(provider);
        row.setDomain(domain);
        row.setMaster(true);
        switch (provider) {
            case "minio" -> {
                row.setEndpoint(minioEndpoint);
                row.setAccessKey(minioAccessKey);
                row.setSecretKey(minioSecretKey);
                row.setBucket(minioBucket);
            }
            case "aliyun", "oss" -> {
                row.setStorageType("aliyun");
                row.setEndpoint(aliyunEndpoint);
                row.setAccessKey(aliyunAccessKey);
                row.setSecretKey(aliyunSecretKey);
                row.setBucket(aliyunBucket);
            }
            case "tencent", "cos" -> {
                row.setStorageType("tencent");
                row.setEndpoint("");
                row.setAccessKey(tencentSecretId);
                row.setSecretKey(tencentSecretKey);
                row.setBucket(tencentBucket);
                row.setRegion(tencentRegion);
            }
            case "rustfs" -> {
                row.setStorageType("rustfs");
                row.setEndpoint(rustfsEndpoint);
                row.setAccessKey(rustfsAccessKey);
                row.setSecretKey(rustfsSecretKey);
                row.setBucket(rustfsBucket);
            }
            default -> {
                row.setStorageType("local");
                row.setBucket(localPath);
            }
        }
        return row;
    }

    private static String extensionOf(String filename) {
        if (filename == null || filename.isBlank()) {
            return "";
        }
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? "local" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
