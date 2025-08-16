package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatusLabelDTO {
    
    private String id;
    
    private String statusLabelId;
    
    @NotBlank(message = "Company ID is required")
    private String companyId;
    
    @NotBlank(message = "Status label name is required")
    @Size(max = 255, message = "Status label name must not exceed 255 characters")
    private String name;
    
    @Pattern(regexp = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$", message = "Color must be a valid hex color code")
    private String color = "#6B7280";
    
    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;
    
    private Boolean isSystemDefault = false;
    
    private Boolean isActive = true;
    
    private Integer sortOrder = 0;
    
    private String createdBy;
    
    private String updatedBy;
} 