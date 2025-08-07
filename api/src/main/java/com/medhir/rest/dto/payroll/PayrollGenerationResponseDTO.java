package com.medhir.rest.dto.payroll;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollGenerationResponseDTO {
    private String message;
    private int totalEmployees;
    private int successfulGenerations;
    private int failedGenerations;
    private List<String> failedEmployeeIds;
    private List<String> failureReasons;
} 