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
    private String categoryId;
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
        fieldDTO.setFieldName(fieldRequest.getName());
        fieldDTO.setFieldType(fieldRequest.getType() != null ? fieldRequest.getType() : "text");
        fieldDTO.setFieldLabel(fieldRequest.getName()); // Use name as label
        fieldDTO.setRequired(fieldRequest.getRequired() != null ? fieldRequest.getRequired() : false);
        fieldDTO.setDefaultValue(fieldRequest.getPlaceholder());
        fieldDTO.setFieldOrder(0); // Will be set properly in service
        fieldDTO.setActive(true);
        
        return fieldDTO;
    }
} 
        fieldDTO.setFieldName(fieldRequest.getName());
        fieldDTO.setFieldType(fieldRequest.getType() != null ? fieldRequest.getType() : "text");
        fieldDTO.setFieldLabel(fieldRequest.getName()); // Use name as label
        fieldDTO.setRequired(fieldRequest.getRequired() != null ? fieldRequest.getRequired() : false);
        fieldDTO.setDefaultValue(fieldRequest.getPlaceholder());
        fieldDTO.setFieldOrder(0); // Will be set properly in service
        fieldDTO.setActive(true);
        
        return fieldDTO;
    }
} 