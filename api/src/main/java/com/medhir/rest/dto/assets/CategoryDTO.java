package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryDTO {
    
    private String id;
    
    private String categoryId;
    
    @NotBlank(message = "Company ID is required")
    private String companyId;
    
    @NotBlank(message = "Category name is required")
    @Size(max = 255, message = "Category name must not exceed 255 characters")
    private String name;
    
    private String categoryCode;
    
    private Boolean isActive = true;
    
    private String createdBy;
    
    private String updatedBy;
    
    // Include sub-categories for hierarchical display
    private List<AssetSubCategoryDTO> subCategories;
} 