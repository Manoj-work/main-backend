package com.example.minioService.health;

import io.minio.BucketExistsArgs;
import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MinioHealthIndicator implements HealthIndicator {

    private final MinioClient minioClient;

    @Override
    public Health health() {
        try {
            // Check if MinIO is reachable by checking a dummy bucket existence (or list buckets)
            boolean up = minioClient.bucketExists(BucketExistsArgs.builder().bucket("attendance").build());
            if (up) {
                return Health.up().withDetail("MinIO", "Bucket exists and connection works").build();
            } else {
                return Health.down().withDetail("MinIO", "Bucket does not exist").build();
            }
        } catch (Exception e) {
            log.error("MinIO readiness check failed", e);
            return Health.down(e).withDetail("MinIO", "Connection failed").build();
        }
    }
}
