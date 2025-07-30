package com.medhir.Attendance.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class FaceRecognitionHealthIndicator implements HealthIndicator {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${PYTHON_FACE_RECOGNITION}")
    private String faceRecognitionUrl;

    @Override
    public Health health() {
        try {
            String url = faceRecognitionUrl + "/health/readiness";
            restTemplate.getForObject(url, String.class);
            return Health.up().withDetail("FaceRecognitionService", "Available").build();
        } catch (Exception e) {
            return Health.down().withDetail("FaceRecognitionService", "Unavailable").withException(e).build();
        }
    }
}
