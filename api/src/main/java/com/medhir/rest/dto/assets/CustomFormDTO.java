package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomFormDTO {
    private String id;
    private String formId;
    private String name;
    private String companyId;
    private String assignedCategoryId;
    private String assignedSubCategoryId;
    private boolean isActive;
    private List<CustomFormFieldDTO> fields;
} 