package com.medhir.rest.model.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "asset_categories")
public class Category {
    
    @Id
    private String id;
    
    @Field("categoryId")
    private String categoryId;
    
    @Field("companyId")
    private String companyId;
    
    @Field("name")
    private String name;
    
    @Field("categoryCode")
    private String categoryCode; // Auto-generated from name (first 3 letters uppercase)
    
    @Field("isActive")
    private Boolean isActive = true;
    
    @Field("createdAt")
    private LocalDateTime createdAt;
    
    @Field("updatedAt")
    private LocalDateTime updatedAt;
    
    @Field("createdBy")
    private String createdBy;
    
    @Field("updatedBy")
    private String updatedBy;
    
    public Category(String name, String companyId, String createdBy) {
        this.name = name;
        this.companyId = companyId;
        this.createdBy = createdBy;
        this.isActive = true;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.categoryCode = generateCategoryCode(name);
    }
    
    private String generateCategoryCode(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "CAT";
        }
        String cleaned = name.replaceAll("[^a-zA-Z]", "").toUpperCase();
        return cleaned.length() >= 3 ? cleaned.substring(0, 3) : cleaned;
    }
    
    public void setName(String name) {
        this.name = name;
        this.categoryCode = generateCategoryCode(name);
    }
    
    // Inner class for Asset Sub Category
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Document(collection = "asset_sub_categories")
    public static class AssetSubCategory {
        
        @Id
        private String id;
        
        @Field("subCategoryId")
        private String subCategoryId;
        
        @Field("categoryId")
        private String categoryId;
        
        @Field("name")
        private String name;
        
        @Field("subCategoryCode")
        private String subCategoryCode; // Auto-generated from name (first 3 letters uppercase)
        
        // Arbitrary prefix for asset ID generation (e.g., "ANYTHING_GOES/ITE-LAP V2")
        @Field("prefix")
        private String prefix;

        // Stores the last Asset ID created for this sub-category (prefix-XXXX)
        @Field("lastAssetId")
        private String lastAssetId;

        @Field("nextSequence")
        private Integer nextSequence = 1;

        @Field("description")
        private String description;
        
        @Field("isActive")
        private Boolean isActive = true;
        
        @Field("createdAt")
        private LocalDateTime createdAt;
        
        @Field("updatedAt")
        private LocalDateTime updatedAt;
        
        @Field("createdBy")
        private String createdBy;
        
        @Field("updatedBy")
        private String updatedBy;
        
        public AssetSubCategory(String categoryId, String name, String description, String createdBy) {
            this.categoryId = categoryId;
            this.name = name;
            this.description = description;
            this.createdBy = createdBy;
            this.isActive = true;
            this.createdAt = LocalDateTime.now();
            this.updatedAt = LocalDateTime.now();
            this.subCategoryCode = generateSubCategoryCode(name);
            this.nextSequence = 1;
        }
        
        private String generateSubCategoryCode(String name) {
            if (name == null || name.trim().isEmpty()) {
                return "SUB";
            }
            String cleaned = name.replaceAll("[^a-zA-Z]", "").toUpperCase();
            return cleaned.length() >= 3 ? cleaned.substring(0, 3) : cleaned;
        }
        
        public void setName(String name) {
            this.name = name;
            this.subCategoryCode = generateSubCategoryCode(name);
        }
    }
} 