package com.example.minioService.service;

import com.example.minioService.util.SnowflakeIDGenerator;
import io.minio.*;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinIOService {

    private final MinioClient minioClient;
    private final SnowflakeIDGenerator snowflakeIDGenerator;

    @Value("${minio.url}")
    private String minioUrl;

    public String generateUniqueID() {
        return String.valueOf(snowflakeIDGenerator.nextId());
    }

    public String uploadFile(String bucketName, String filePath, MultipartFile file) {
        try {
            if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build())) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            }

            String contentType = file.getContentType();
            if (contentType == null) {
                contentType = "application/octet-stream"; // fallback for unknown types
            }

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(filePath)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(contentType)
                            .build()
            );

            String fileUrl = minioUrl + "/" + bucketName + "/" + filePath;
            log.info("File uploaded: {}", fileUrl);
            return fileUrl;

        } catch (Exception e) {
            log.error("Upload failed: {}", e.getMessage());
            throw new RuntimeException("File upload failed", e);
        }
    }
    public InputStream getObject(String bucket, String objectName) {
        try {
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .build()
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to get object", e);
        }
    }



}
