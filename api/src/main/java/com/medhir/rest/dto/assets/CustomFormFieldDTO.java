package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomFormFieldDTO {
    private String id;
    private String fieldName;
    private String fieldType;
    private String fieldLabel;
    private boolean isRequired;
    private String defaultValue;
    private Map<String, Object> validationRules;
    private int fieldOrder;
    private boolean isActive;
    private String[] options;
    private String[] allowedFileTypes;
    private Long maxFileSize;
} 