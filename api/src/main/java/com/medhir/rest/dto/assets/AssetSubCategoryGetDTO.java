package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssetSubCategoryGetDTO {
    private String subCategoryId;
    private String categoryId;
    private String name;
    private String subCategoryCode;
    private Boolean isActive = true;
    private String createdBy;
    private String updatedBy;
} 