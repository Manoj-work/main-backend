package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class IDFormattingDTO {
    
    private String id;
    
    private String formattingRuleId;
    
    @NotBlank(message = "Category ID is required")
    private String categoryId;
    
    @NotBlank(message = "Company ID is required")
    private String companyId;
    
    @NotBlank(message = "Format pattern is required")
    private String formatPattern; // e.g., "{CATEGORY_CODE}-{SUB_CATEGORY_CODE}-{NUMBER}"
    
    private String categoryCode;
    
    private String subCategoryCode;
    
    @Min(value = 1, message = "Start number must be at least 1")
    private Integer startNumber = 1;
    
    @Min(value = 1, message = "Number padding must be at least 1")
    @Max(value = 10, message = "Number padding cannot exceed 10")
    private Integer numberPadding = 3;
    
    private String separator = "-";
    
    private Boolean isActive = true;
    
    private String createdBy;
    
    private String updatedBy;
    
    // Legacy fields for backward compatibility
    private String idFormattingId;
    
    private String prefix;
    
    private String objectId;
} 