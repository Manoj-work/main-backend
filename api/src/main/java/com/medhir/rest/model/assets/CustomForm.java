package com.medhir.rest.model.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "custom_forms")
public class CustomForm {
    
    @Id
    private String id;
    
    @Field("formId")
    private String formId;
    
    @Field("companyId")
    private String companyId;
    
    @Field("title")
    private String title;
    
    @Field("description")
    private String description;
    
    @Field("categoryType")
    private String categoryType; // "asset", "employee", "sales", "hr"
    
    @Field("categoryId")
    private String categoryId; // For asset-specific forms
    
    @Field("formConfig")
    private JsonNode formConfig; // JSON-based field definitions
    
    @Field("isActive")
    private Boolean isActive = true;
    
    @Field("createdBy")
    private String createdBy;
    
    @Field("updatedBy")
    private String updatedBy;
    
    @Field("createdAt")
    private LocalDateTime createdAt;
    
    @Field("updatedAt")
    private LocalDateTime updatedAt;
    
    // Legacy fields for backward compatibility
    @Field("name")
    private String name;
    
    @Field("assignedCategoryId")
    private String assignedCategoryId;

    // New: assigned sub-category under the category (for asset-specific forms)
    @Field("assignedSubCategoryId")
    private String assignedSubCategoryId;
    
    // Field for storing form fields (for compatibility with mapper)
    @Field("fields")
    private List<CustomFormField> fields;
    
    public CustomForm(String title, String categoryType, String companyId, String createdBy) {
        this.title = title;
        this.categoryType = categoryType;
        this.companyId = companyId;
        this.createdBy = createdBy;
        this.isActive = true;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }
    
    // Additional compatibility methods
    public void setActive(Boolean active) {
        this.isActive = active;
    }
    
    @com.fasterxml.jackson.annotation.JsonIgnore
    public Boolean isActive() {
        return this.isActive;
    }
    
    // Inner class for Custom Form Field
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomFormField {
        
        @Field("id")
        private String id;
        
        @Field("fieldName")
        private String fieldName;
        
        @Field("fieldType")
        private String fieldType; // text, number, date, file, select, checkbox, radio
        
        @Field("fieldLabel")
        private String fieldLabel;
        
        @Field("isRequired")
        private boolean isRequired;
        
        @Field("defaultValue")
        private String defaultValue;
        
        @Field("validationRules")
        private Map<String, Object> validationRules;
        
        @Field("fieldOrder")
        private int fieldOrder;
        
        @Field("isActive")
        private boolean isActive;
        
        // For select, radio fields
        @Field("options")
        private String[] options;
        
        // For file fields
        @Field("allowedFileTypes")
        private String[] allowedFileTypes;
        
        @Field("maxFileSize")
        private Long maxFileSize; // in bytes
        
        public CustomFormField(String fieldName, String fieldType, String fieldLabel, boolean isRequired, int fieldOrder) {
            this.fieldName = fieldName;
            this.fieldType = fieldType;
            this.fieldLabel = fieldLabel;
            this.isRequired = isRequired;
            this.fieldOrder = fieldOrder;
            this.isActive = true;
        }
    }
    
    // Inner class for Custom Form Data
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Document(collection = "customFormData")
    public static class CustomFormData {
        
        @Id
        private String id;
        
        @Field("formId")
        private String formId;
        
        @Field("assetId")
        private String assetId;
        
        @Field("fieldData")
        private Map<String, Object> fieldData; // fieldId -> value
        
        @Field("fileData")
        private Map<String, String> fileData; // fieldId -> filePath
        
        @Field("createdBy")
        private String createdBy;
        
        @Field("createdAt")
        private LocalDateTime createdAt;
        
        @Field("updatedAt")
        private LocalDateTime updatedAt;
        
        public CustomFormData(String formId, String assetId, String createdBy) {
            this.formId = formId;
            this.assetId = assetId;
            this.createdBy = createdBy;
            this.createdAt = LocalDateTime.now();
            this.updatedAt = LocalDateTime.now();
        }
    }
} 