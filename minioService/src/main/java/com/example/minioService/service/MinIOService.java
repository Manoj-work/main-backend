package com.example.minioService.service;

import com.example.minioService.util.SnowflakeIDGenerator;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.BucketExistsArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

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

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(filePath)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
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
}
