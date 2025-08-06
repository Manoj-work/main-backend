package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomFormDataDTO {
    private String id;
    private String formId;
    private String assetId;
    private Map<String, Object> fieldData;
    private Map<String, String> fileData;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
} 