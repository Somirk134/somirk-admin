package com.somirk.platform.core.file.storage;

import com.somirk.platform.shared.api.ApiExceptions;

import com.somirk.platform.core.file.entity.SysFileConfig;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;

import java.io.InputStream;

public class MinioObjectStorage implements ObjectStorage {
    private final MinioClient client;
    private final String bucket;
    private final String domain;

    public MinioObjectStorage(SysFileConfig config) {
        this.client = MinioClient.builder()
                .endpoint(config.getEndpoint())
                .credentials(config.getAccessKey(), config.getSecretKey())
                .build();
        this.bucket = config.getBucket();
        this.domain = config.getDomain() == null ? "" : config.getDomain().replaceAll("/$", "");
    }

    @Override
    public StoredObject put(InputStream data, long size, String contentType, String objectKey) {
        try {
            ensureBucket();
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(data, size, -1)
                    .contentType(contentType == null ? "application/octet-stream" : contentType)
                    .build());
            String url = domain.isBlank()
                    ? configPublicUrl(objectKey)
                    : domain + "/" + objectKey;
            return new StoredObject(objectKey, url, size, contentType);
        } catch (Exception e) {
            throw ApiExceptions.conflict("MinIO 上传失败：" + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
        } catch (Exception ignored) {
        }
    }

    @Override
    public void testConnection() {
        try {
            ensureBucket();
        } catch (Exception e) {
            throw ApiExceptions.conflict("MinIO 连接失败：" + e.getMessage(), e);
        }
    }

    private void ensureBucket() throws Exception {
        boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }

    private String configPublicUrl(String objectKey) {
        return "/uploads/" + objectKey;
    }
}
