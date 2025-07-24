package com.example.minioService.controller;

import com.example.minioService.service.MinIOService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/minio")
@RequiredArgsConstructor
@Slf4j
public class MinIOController {

    private final MinIOService minIOService;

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
}
