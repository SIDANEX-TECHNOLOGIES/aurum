package com.aurum.tenant.service;

import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.http.Method;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class AssetStorageService {

    private final MinioClient minioClient;
    private final String bucketName;

    public AssetStorageService(
            @Value("${aurum.minio.url:http://localhost:9000}") String url,
            @Value("${aurum.minio.access-key:minioadmin}") String accessKey,
            @Value("${aurum.minio.secret-key:minioadmin}") String secretKey,
            @Value("${aurum.minio.bucket:aurum-assets}") String bucketName) {
        this.bucketName = bucketName;
        this.minioClient = MinioClient.builder()
                .endpoint(url)
                .credentials(accessKey, secretKey)
                .build();
    }

    public String generatePresignedUploadUrl(UUID tenantId, String filename) {
        try {
            String objectKey = "tenants/" + tenantId + "/branding/" + UUID.randomUUID() + "-" + filename;
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.PUT)
                            .bucket(bucketName)
                            .object(objectKey)
                            .expiry(15, TimeUnit.MINUTES)
                            .build()
            );
        } catch (Exception e) {
            log.warn("MinIO presigned URL generation fallback for local dev: {}", e.getMessage());
            return "http://localhost:9000/" + bucketName + "/tenants/" + tenantId + "/branding/" + filename;
        }
    }
}
