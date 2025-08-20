package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LocationDTO {
    
    private String id;
    
    private String locationId;
    
    @NotBlank(message = "Company ID is required")
    private String companyId;
    
    @NotBlank(message = "Location name is required")
    @Size(max = 255, message = "Location name must not exceed 255 characters")
    private String name;
    
    private Boolean isActive = true;
    
    private String createdBy;
    
    private String updatedBy;
} 