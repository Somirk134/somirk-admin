package com.somirk.platform.core.file;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
public class MinioObjectStorage implements ObjectStorage {
    private final MinioClient client;
    private final String bucket;

    public MinioObjectStorage(MinioClient client, @Value("${somirk.storage.bucket:somirk-files}") String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    @Override
    public StoredObject put(String originalName, String contentType, long size, InputStream content) throws Exception {
        ensureBucket();
        var safeName = originalName == null ? "file" : originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        var date = LocalDate.now(ZoneOffset.UTC);
        var objectKey = "%d/%02d/%02d/%s-%s".formatted(date.getYear(), date.getMonthValue(), date.getDayOfMonth(), UUID.randomUUID(), safeName);
        client.putObject(PutObjectArgs.builder()
                .bucket(bucket).object(objectKey).contentType(contentType)
                .stream(content, size, -1L).build());
        return new StoredObject(bucket, objectKey, originalName, size, contentType);
    }

    private void ensureBucket() throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }
    }
}
