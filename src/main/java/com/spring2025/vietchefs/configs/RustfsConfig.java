package com.spring2025.vietchefs.configs;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RustfsConfig {

    @Value("${storage.s3.endpoint:${minio.endpoint:http://localhost:9000}}")
    private String endpoint;

    @Value("${storage.s3.access-key:${RUSTFS_ACCESS_KEY:${minio.access-key}}}")
    private String accessKey;

    @Value("${storage.s3.secret-key:${RUSTFS_SECRET_KEY:${minio.secret-key}}}")
    private String secretKey;

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }
}
