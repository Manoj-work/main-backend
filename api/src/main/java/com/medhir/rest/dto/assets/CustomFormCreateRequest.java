package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomFormCreateRequest {
    private String name;
    private String companyId;
    
    // Support both formats
    @JsonProperty("categoryId")
    private String categoryId;
    
    @JsonProperty("assignedCategoryId")
    private String assignedCategoryId;

    // New: assigned sub-category id from frontend
    @JsonProperty("assignedSubCategoryId")
    private String assignedSubCategoryId;
    
    // Support both formats
    @JsonProperty("enabled")
    private Boolean enabled;
    
    @JsonProperty("isActive")
    private Boolean isActive;
    
    private List<FieldRequest> fields;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldRequest {
        // Support frontend format
        private String name;
        private String type;
        private String label;
        private Boolean required;
        private String placeholder;
        private String[] options;
        
        // Support API format
        private String fieldName;
        private String fieldType;
        private String fieldLabel;
        private Boolean isRequired;
        private String defaultValue;
        private Integer fieldOrder;
    }
    
    // Convert to CustomFormDTO
    public CustomFormDTO toCustomFormDTO() {
        CustomFormDTO dto = new CustomFormDTO();
        dto.setName(this.name);
        dto.setCompanyId(this.companyId);
        
        // Handle categoryId vs assignedCategoryId
        if (this.assignedCategoryId != null) {
            dto.setAssignedCategoryId(this.assignedCategoryId);
        } else if (this.categoryId != null) {
            dto.setAssignedCategoryId(this.categoryId);
        }
        
        // Handle enabled vs isActive
        if (this.isActive != null) {
            dto.setActive(this.isActive);
        } else if (this.enabled != null) {
            dto.setActive(this.enabled);
        } else {
            dto.setActive(true); // Default to active
        }
        // Map assigned sub-category if provided
        if (this.assignedSubCategoryId != null) {
            dto.setAssignedSubCategoryId(this.assignedSubCategoryId);
        }
        
        // Convert fields
        if (this.fields != null) {
            dto.setFields(this.fields.stream()
                .map(this::convertField)
                .collect(Collectors.toList()));
        }
        
        return dto;
    }
    
    private CustomFormFieldDTO convertField(FieldRequest fieldRequest) {
        CustomFormFieldDTO fieldDTO = new CustomFormFieldDTO();
        
        // Handle field name
        if (fieldRequest.getFieldName() != null) {
            fieldDTO.setFieldName(fieldRequest.getFieldName());
        } else if (fieldRequest.getName() != null) {
            fieldDTO.setFieldName(fieldRequest.getName());
        }
        
        // Handle field type
        if (fieldRequest.getFieldType() != null) {
            fieldDTO.setFieldType(fieldRequest.getFieldType());
        } else if (fieldRequest.getType() != null) {
            fieldDTO.setFieldType(fieldRequest.getType());
        } else {
            fieldDTO.setFieldType("text"); // Default to text
        }
        
        // Handle field label
        if (fieldRequest.getFieldLabel() != null) {
            fieldDTO.setFieldLabel(fieldRequest.getFieldLabel());
        } else if (fieldRequest.getLabel() != null) {
            fieldDTO.setFieldLabel(fieldRequest.getLabel());
        } else if (fieldRequest.getName() != null) {
            // Use name as label if no label provided
            fieldDTO.setFieldLabel(capitalizeFirst(fieldRequest.getName()));
        }
        
        // Handle required
        if (fieldRequest.getIsRequired() != null) {
            fieldDTO.setRequired(fieldRequest.getIsRequired());
        } else if (fieldRequest.getRequired() != null) {
            fieldDTO.setRequired(fieldRequest.getRequired());
        } else {
            fieldDTO.setRequired(false); // Default to not required
        }
        
        // Handle default value
        if (fieldRequest.getDefaultValue() != null) {
            fieldDTO.setDefaultValue(fieldRequest.getDefaultValue());
        } else if (fieldRequest.getPlaceholder() != null) {
            fieldDTO.setDefaultValue(fieldRequest.getPlaceholder());
        }
        
        // Handle field order
        if (fieldRequest.getFieldOrder() != null) {
            fieldDTO.setFieldOrder(fieldRequest.getFieldOrder());
        } else {
            fieldDTO.setFieldOrder(0); // Will be set properly in service
        }
        
        // Handle options
        if (fieldRequest.getOptions() != null) {
            fieldDTO.setOptions(fieldRequest.getOptions());
        }
        
        fieldDTO.setActive(true);
        
        return fieldDTO;
    }
    
    private String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
} 