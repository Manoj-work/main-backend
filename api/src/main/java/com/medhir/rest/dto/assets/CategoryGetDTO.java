package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryGetDTO {
    private String categoryId;
    private String companyId;
    private String name;
    private String categoryCode;
    private Boolean isActive = true;
    private String createdBy;
    private String updatedBy;
    private List<AssetSubCategoryGetDTO> subCategories;
} 