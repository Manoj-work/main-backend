package com.medhir.rest.dto.payroll;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendPayslipsResponseDTO {
    
    private String message;
    private int totalEmployees;
    private int successfulUpdates;
    private int failedUpdates;
    private List<String> failedEmployeeIds;
    private List<String> failureReasons;
} 