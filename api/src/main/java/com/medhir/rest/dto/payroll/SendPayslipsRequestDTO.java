package com.medhir.rest.dto.payroll;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SendPayslipsRequestDTO {
    
    @NotEmpty(message = "Employee IDs list cannot be empty")
    private List<String> employeeIds;
} 