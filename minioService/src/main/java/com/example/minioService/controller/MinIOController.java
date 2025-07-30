package com.example.minioService.controller;

import com.example.minioService.service.MinIOService;
import io.minio.MinioClient;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@RestController
@RequestMapping("/minio")
@RequiredArgsConstructor
@Slf4j
public class MinIOController {

    private final MinIOService minIOService;
    private final MinioClient minioClient;
    @PostMapping("/upload")
    public ResponseEntity<String> uploadFile(
            @RequestParam("bucketName") String bucketName,
            @RequestParam("filePath") String filePath,
            @RequestParam("file") MultipartFile file) {

        log.info("Received file upload request.");
        log.info("Bucket: {}, FilePath: {}, OriginalFilename: {}, Size: {} bytes, ContentType: {}",
                bucketName, filePath, file.getOriginalFilename(), file.getSize(), file.getContentType());

        String fileUrl = minIOService.uploadFile(bucketName, filePath, file);

        log.info("File uploaded successfully. Accessible at: {}", fileUrl);
        return ResponseEntity.ok(fileUrl);
    }

    @GetMapping("/generate-uuid")
    public ResponseEntity<String> generateUUID() {
        String generatedId = minIOService.generateUniqueID();
        log.info("Generated UUID using SnowflakeIDGenerator: {}", generatedId);
        return ResponseEntity.ok(generatedId);
    }

    @GetMapping("/{bucket}/**")
    public void serveObject(
            @PathVariable String bucket,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        try {
            // Extract the objectName (everything after /minio/{bucket}/)
            String fullPath = request.getRequestURI(); // e.g. /minio/lead/folder/image.jpg
            String prefix = "/minio/" + bucket + "/";
            String objectName = fullPath.substring(prefix.length());

            log.info("Fetching object - bucket: {}, object: {}", bucket, objectName);

            InputStream stream = minIOService.getObject(bucket, objectName);

            // Optional: fetch MIME type from MinIO
            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder().bucket(bucket).object(objectName).build()
            );
            response.setContentType(stat.contentType());

            // Stream to response
            StreamUtils.copy(stream, response.getOutputStream());
            response.flushBuffer();

        } catch (Exception e) {
            log.error("Error while serving file: {}", e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

}
