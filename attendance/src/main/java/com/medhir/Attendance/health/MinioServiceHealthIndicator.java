package com.medhir.Attendance.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class MinioServiceHealthIndicator implements HealthIndicator {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${minio.serviceUrl}")
    private String minioServiceUrl;

    @Override
    public Health health() {
        try {
            String url = minioServiceUrl + "/actuator/health/readiness";
            restTemplate.getForObject(url, String.class);
            return Health.up().withDetail("MinioService", "Available").build();
        } catch (Exception e) {
            return Health.down().withDetail("MinioService", "Unavailable").withException(e).build();
        }
    }
}
