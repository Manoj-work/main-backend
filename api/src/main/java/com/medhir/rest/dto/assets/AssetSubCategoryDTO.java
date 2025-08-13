package com.medhir.rest.dto.assets;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssetSubCategoryDTO {
    
    private String id;
    
    private String subCategoryId;
    
    @NotBlank(message = "Category ID is required")
    private String categoryId;
    
    @NotBlank(message = "Sub-category name is required")
    @Size(max = 255, message = "Sub-category name must not exceed 255 characters")
    private String name;
    
    private String prefix;
    
    private Integer suffix;
    

    
    private Boolean isActive = true;
    
    private String createdBy;
    
    private String updatedBy;
} 