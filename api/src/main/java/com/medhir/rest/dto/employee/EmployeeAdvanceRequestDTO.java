package com.medhir.rest.dto.employee;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeAdvanceRequestDTO {

    @NotBlank(message = "Company ID is required")
    private String companyId;

    @NotBlank(message = "Employee ID is required")
    private String employeeId;

    @NotNull(message = "Month is required")
    @Min(value = 1, message = "Month must be between 1 and 12")
    @Max(value = 12, message = "Month must be between 1 and 12")
    private Integer month;

    @NotNull(message = "Year is required")
    private Integer year;

    @NotNull(message = "This month advance amount is required")
    @Min(value = 0, message = "This month advance amount cannot be negative")
    private Float thisMonthAdvance;

    @NotNull(message = "Deducted amount is required")
    @Min(value = 0, message = "Deducted amount cannot be negative")
    private Float deductedThisMonth;
}
