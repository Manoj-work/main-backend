package com.medhir.rest.dto.assets;

import com.fasterxml.jackson.annotation.JsonProperty;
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
    private String prefix;
    private Integer nextSequence;
    @JsonProperty("assetId")
    private String lastAssetId;
    private Boolean isActive = true;
    private String createdBy;
    private String updatedBy;
} 