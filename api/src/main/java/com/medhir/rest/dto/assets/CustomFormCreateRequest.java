package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomFormCreateRequest {
    @NotBlank(message = "Form name is required")
    private String name;
    
    private String companyId;
    
    @NotBlank(message = "Category ID is required")
    private String categoryId;
    
    @NotBlank(message = "Sub-category ID is required")
    private String subCategoryId;
    
    private Boolean enabled;
    
    private List<FieldRequest> fields;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldRequest {
        private String name;
        private String type;
        private Boolean required;
        private String placeholder;
        private List<String> dropdownOptions; // Added dropdown options field
    }
    
    // Convert to CustomFormDTO
    public CustomFormDTO toCustomFormDTO() {
        CustomFormDTO dto = new CustomFormDTO();
        dto.setName(this.name);
        dto.setCompanyId(this.companyId);
        dto.setAssignedCategoryId(this.categoryId);
        dto.setAssignedSubCategoryId(this.subCategoryId);
        dto.setActive(this.enabled != null ? this.enabled : true); // Default to true if not specified
        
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
        // Map frontend field names to backend DTO field names
        fieldDTO.setFieldName(fieldRequest.getName());
        fieldDTO.setFieldType(fieldRequest.getType() != null ? fieldRequest.getType() : "text");
        fieldDTO.setFieldLabel(fieldRequest.getName()); // Use name as label
        fieldDTO.setRequired(fieldRequest.getRequired() != null ? fieldRequest.getRequired() : false);
        fieldDTO.setDefaultValue(fieldRequest.getPlaceholder()); // Map placeholder to defaultValue for backend compatibility
        fieldDTO.setPlaceholder(fieldRequest.getPlaceholder()); // Also set placeholder for frontend compatibility
        fieldDTO.setFieldOrder(0); // Will be set properly in service
        fieldDTO.setActive(true);
        fieldDTO.setDropdownOptions(fieldRequest.getDropdownOptions()); // Set dropdown options
        
        return fieldDTO;
    }
} 