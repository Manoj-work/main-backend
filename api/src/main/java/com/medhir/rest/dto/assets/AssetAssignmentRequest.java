package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssetAssignmentRequest {
    
    private String employeeId;
    private String employeeName;
    private String departmentId;
    private String departmentName;
    private String assignedBy;
} 