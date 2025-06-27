package com.medhir.Attendance.health;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.net.HttpURLConnection;
import java.net.URL;

@Slf4j
@Component
public class ReadinessHealthIndicator implements HealthIndicator {

    @Value("${face.service.url}")
    private String faceServiceUrl; // e.g., http://192.168.0.200:8083/health

    @Value("${minio.serviceUrl}")
    private String minioUrl; // e.g., http://192.168.0.200:9000 or https://minio-db-dev.medhir.in

    @Override
    public Health health() {
        boolean faceUp = pingService(faceServiceUrl);
        boolean minioUp = pingService(minioUrl);

        if (faceUp && minioUp) {
            return Health.up()
                    .withDetail("PythonFaceService", "Available")
                    .withDetail("MinIOService", "Available")
                    .build();
        } else {
            return Health.down()
                    .withDetail("PythonFaceService", faceUp ? "Available" : "Unavailable")
                    .withDetail("MinIOService", minioUp ? "Available" : "Unavailable")
                    .build();
        }
    }

    private boolean pingService(String urlStr) {
        try {
            if (!urlStr.startsWith("http")) urlStr = "http://" + urlStr;
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(2000); // 2 sec timeout
            conn.setReadTimeout(2000);
            conn.setRequestMethod("GET");
            int responseCode = conn.getResponseCode();
            return responseCode >= 200 && responseCode < 400;
        } catch (Exception e) {
            log.warn("Health check failed for {}", urlStr, e);
            return false;
        }
    }
}
