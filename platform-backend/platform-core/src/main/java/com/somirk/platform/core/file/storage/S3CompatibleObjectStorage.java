package com.somirk.platform.core.file.storage;

import com.somirk.platform.shared.api.ApiExceptions;

import com.somirk.platform.core.file.entity.SysFileConfig;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.InputStream;
import java.net.URI;

public class S3CompatibleObjectStorage implements ObjectStorage {
    private final S3Client client;
    private final String bucket;
    private final String domain;

    public S3CompatibleObjectStorage(SysFileConfig config) {
        String region = config.getRegion() == null || config.getRegion().isBlank() ? "us-east-1" : config.getRegion();
        var builder = S3Client.builder()
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(config.getAccessKey(), config.getSecretKey())))
                .region(Region.of(region))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
        if (config.getEndpoint() != null && !config.getEndpoint().isBlank()) {
            builder.endpointOverride(URI.create(config.getEndpoint()));
        }
        this.client = builder.build();
        this.bucket = config.getBucket();
        this.domain = config.getDomain() == null ? "" : config.getDomain().replaceAll("/$", "");
    }

    @Override
    public StoredObject put(InputStream data, long size, String contentType, String objectKey) {
        try {
            ensureBucket();
            client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(objectKey)
                            .contentType(contentType == null ? "application/octet-stream" : contentType)
                            .build(),
                    RequestBody.fromInputStream(data, size));
            String url = domain.isBlank() ? "/uploads/" + objectKey : domain + "/" + objectKey;
            return new StoredObject(objectKey, url, size, contentType);
        } catch (Exception e) {
            throw ApiExceptions.conflict("对象存储上传失败：" + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(objectKey).build());
        } catch (Exception ignored) {
        }
    }

    @Override
    public void testConnection() {
        try {
            ensureBucket();
        } catch (Exception e) {
            throw ApiExceptions.conflict("对象存储连接失败：" + e.getMessage(), e);
        }
    }

    private void ensureBucket() {
        try {
            client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
        } catch (Exception e) {
            client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
        }
    }
}
