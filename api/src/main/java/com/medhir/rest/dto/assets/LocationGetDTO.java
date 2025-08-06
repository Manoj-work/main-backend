package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LocationGetDTO {
    private String locationId;
    private String companyId;
    private String name;
    private Boolean isActive = true;
    private String createdBy;
    private String updatedBy;
} 