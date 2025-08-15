package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomFormDTO {
    private String id;
    private String formId;
    private String name;
    private String description;
    private String companyId;
    private String assignedCategoryId;
    private String assignedSubCategoryId;
    private String createdBy;
    private String updatedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private boolean isActive;
    private List<CustomFormFieldDTO> fields;
} 