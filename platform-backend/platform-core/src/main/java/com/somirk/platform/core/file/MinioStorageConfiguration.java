package com.somirk.platform.core.file;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioStorageConfiguration {
    @Bean
    MinioClient minioClient(
            @Value("${somirk.storage.endpoint:http://localhost:9000}") String endpoint,
            @Value("${somirk.storage.access-key:somirk}") String accessKey,
            @Value("${somirk.storage.secret-key:somirk_minio_dev}") String secretKey) {
        return MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
    }
}

