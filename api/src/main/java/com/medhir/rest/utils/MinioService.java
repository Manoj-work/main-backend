package com.medhir.rest.utils;

import com.medhir.rest.dto.AllowedFileExtension;
import com.medhir.rest.exception.BadRequestException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class MinioService {


    @Value("${minio.serviceUrl}")
    private String minioserviceUrl;

    @Value("${minio.attendanceBucketName}")
    private String attendanceBucketName;

    @Value("${minio.expenseBucketName}")
    private String expenseBucketName;

    @Value("${minio.documentBucketName}")
    private String documentBucketName;

    @Value("${minio.billsBucketName}")
    private String billsBucketName;

    @Value("${minio.receiptBucketName}")
    private String receiptBucketName;

    @Value("${minio.assetBucketName}")
    private String assetBucketName;

    @Value("${minio.vendorsBucketName}")
    private String vendorsBucketName;

    RestTemplate restTemplate = new RestTemplate();

    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;

    public String generateUUID() {
        try {
            return restTemplate.getForObject(minioserviceUrl + "/minio/generate-uuid", String.class);
        } catch (Exception ex) {
            // Fallback to local Snowflake ID to avoid blocking uploads if MinIO UUID endpoint is unavailable
            try {
                return String.valueOf(snowflakeIdGenerator.nextId());
            } catch (Exception ignored) {
                // Final fallback
                return java.util.UUID.randomUUID().toString();
            }
        }
    }
    public String uploadFile(String bucketName, MultipartFile file, String employeeId) {

        String originalFileName = file.getOriginalFilename();
        if (!AllowedFileExtension.isAllowed(originalFileName)) {
            throw new BadRequestException("Only files with extensions " + AllowedFileExtension.getAllExtensions() + " are allowed for upload.");
        }


        String uniqueId = generateUUID();
        String cleanedFileName = file.getOriginalFilename().trim().replaceAll("\\s+", "_");
        String filePath = employeeId + "/" + uniqueId + "_" + cleanedFileName;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("bucketName", bucketName);
        body.add("filePath", filePath);

        // Correctly wrap file with its own headers
        HttpHeaders fileHeaders = new HttpHeaders();
        fileHeaders.setContentType(MediaType.parseMediaType(file.getContentType()));
        HttpEntity<Resource> filePart = new HttpEntity<>(file.getResource(), fileHeaders);

        body.add("file", filePart);

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(
                minioserviceUrl + "/minio/upload", requestEntity, String.class);

        return response.getBody();
    }



    public String uploadProfileImage(MultipartFile file,String employeeId){
        return uploadFile(documentBucketName,file,employeeId);
    }

    public String uploadDocumentsImg(MultipartFile file, String employeeId){
        return uploadFile(documentBucketName,file,employeeId);
    }
    public String UploadexpensesImg(MultipartFile file, String projectId){
        return uploadFile(expenseBucketName,file,projectId);
    }

    public String uploadBillAttachment(MultipartFile file, String billId) {
        return uploadFile(billsBucketName, file, billId);
    }
    public String uploadVendorAttachment(MultipartFile file, String vendorId) {
        return uploadFile(vendorsBucketName, file, vendorId);
    }
    public String uploadReceiptAttachment(MultipartFile file, String receiptNumber) {
        return uploadFile(receiptBucketName, file, receiptNumber);
    }

    public String uploadPaymentProof(MultipartFile file, String paymentId) {
        return uploadFile(billsBucketName, file, paymentId);
    }

    public String uploadAssetInvoice(MultipartFile file, String vendorId) {
        return uploadFile(assetBucketName, file, vendorId);
    }

    /**
     * Upload a generic asset-related document to the asset bucket.
     * ownerId can be an assetId, vendorId, or any grouping key. If null/blank, uses "assets".
     */
    public String uploadAssetDocument(MultipartFile file, String ownerId) {
        String effectiveOwner = (ownerId != null && !ownerId.trim().isEmpty()) ? ownerId.trim() : "assets";
        return uploadFile(assetBucketName, file, effectiveOwner);
    }

    public void streamImageFromMinio(String bucket, String objectName, HttpServletResponse response) throws IOException {
        String minioUrl = minioserviceUrl + "/minio/" + bucket + "/" + objectName;

        restTemplate.execute(
                minioUrl,
                HttpMethod.GET,
                null,
                clientHttpResponse -> {
                    MediaType contentType = clientHttpResponse.getHeaders().getContentType();
                    long contentLength = clientHttpResponse.getHeaders().getContentLength();

                    // Set content type correctly, fallback to octet-stream
                    response.setContentType(
                            contentType != null ? contentType.toString() : "application/octet-stream"
                    );

//                    // Always force download for non-image/pdf
//                    response.setHeader("Content-Disposition", "attachment; filename=\"" + objectName + "\"");

                    // Determine disposition: inline for image/pdf, attachment otherwise
                    String disposition;
                    if (contentType != null && (contentType.toString().startsWith("image/") || contentType.toString().equals("application/pdf"))) {
                        disposition = "inline; filename=\"" + objectName + "\"";
                    } else {
                        disposition = "attachment; filename=\"" + objectName + "\"";
                    }
                    response.setHeader("Content-Disposition", disposition);

                    // Optional but better to set if known
                    if (contentLength > 0) {
                        response.setContentLengthLong(contentLength);
                    }

                    // Copy binary stream directly
                    StreamUtils.copy(clientHttpResponse.getBody(), response.getOutputStream());
                    response.flushBuffer();

                    return null;
                }
        );
    }




}
