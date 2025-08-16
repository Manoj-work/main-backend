package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatusLabelGetDTO {
    private String statusLabelId;
    private String companyId;
    private String name;
    private String color;
    private String description;
    private Boolean isSystemDefault;
    private Boolean isActive = true;
    private Integer sortOrder;
    private String createdBy;
    private String updatedBy;
} 