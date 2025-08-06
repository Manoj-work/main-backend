package com.medhir.rest.model.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "asset_id_formatting_rules")
public class IDFormatting {
    
    @Id
    private String id; // MongoDB ObjectId
    
    @Field("formattingRuleId")
    private String formattingRuleId; // IDF-{snowflakeId}
    
    @Field("categoryId")
    private String categoryId;
    
    @Field("companyId")
    private String companyId;
    
    @Field("formatPattern")
    private String formatPattern; // e.g., "{CATEGORY_CODE}-{SUB_CATEGORY_CODE}-{NUMBER}"
    
    @Field("categoryCode")
    private String categoryCode;
    
    @Field("subCategoryCode")
    private String subCategoryCode;
    
    @Field("startNumber")
    private Integer startNumber = 1;
    
    @Field("numberPadding")
    private Integer numberPadding = 3; // Number of digits (e.g., 3 = 001, 002, etc.)
    
    @Field("separator")
    private String separator = "-";
    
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
    
    // Legacy fields for backward compatibility
    @Field("prefix")
    private String prefix;
    
    @Field("objectId")
    private String objectId;
    
    @Field("currentNumber")
    private Integer currentNumber;
    
    public IDFormatting(String categoryId, String companyId, String formatPattern, String categoryCode, String createdBy) {
        this.categoryId = categoryId;
        this.companyId = companyId;
        this.formatPattern = formatPattern;
        this.categoryCode = categoryCode;
        this.createdBy = createdBy;
        this.isActive = true;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }
    
    // Legacy constructor for backward compatibility
    public IDFormatting(String categoryId, String prefix, String objectId, Integer startNumber) {
        this.categoryId = categoryId;
        this.prefix = prefix;
        this.objectId = objectId;
        this.startNumber = startNumber;
        this.currentNumber = startNumber;
        this.isActive = true;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }
} 