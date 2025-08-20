package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomFormResponseDTO {
    private String id;
    private String formId;
    private String companyId;
    private String name;
    private String assignedCategoryId;
    private String assignedSubCategoryId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<CustomFormFieldDTO> fields;
}
