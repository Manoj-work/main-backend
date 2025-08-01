package com.medhir.rest.dto.settings;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CompanyPayrollSettingsDTO {

    @NotBlank(message = "Company ID is required")
    private String companyId;

    private String settingsId;

    @NotNull(message = "Basic percentage is required")
    @DecimalMin(value = "0.0", message = "Basic percentage must be at least 0")
    @DecimalMax(value = "100.0", message = "Basic percentage cannot exceed 100")
    private Double basicPercentage = 40.0;

    @NotNull(message = "HRA percentage is required")
    @DecimalMin(value = "0.0", message = "HRA percentage must be at least 0")
    @DecimalMax(value = "100.0", message = "HRA percentage cannot exceed 100")
    private Double hraPercentage = 40.0;

    @NotNull(message = "Employer PF percentage is required")
    @DecimalMin(value = "0.0", message = "Employer PF percentage must be at least 0")
    @DecimalMax(value = "100.0", message = "Employer PF percentage cannot exceed 100")
    private Double employerPfPercentage = 12.0;

    @NotNull(message = "Employee PF percentage is required")
    @DecimalMin(value = "0.0", message = "Employee PF percentage must be at least 0")
    @DecimalMax(value = "100.0", message = "Employee PF percentage cannot exceed 100")
    private Double employeePfPercentage = 12.0;

    @NotNull(message = "PF cap is required")
    @DecimalMin(value = "0.0", message = "PF cap must be at least 0")
    private Double pfCap = 1800.0;

    private Double professionalTaxThreshold = 25000.0;
    private Double professionalTaxAmountAboveThreshold = 200.0;
    private Double professionalTaxAmountBelowThreshold = 0.0;

    @NotNull(message = "Payroll enablement date is required")
    @DecimalMin(value = "1", message = "Payroll enablement date must be at least 1")
    @DecimalMax(value = "31", message = "Payroll enablement date cannot exceed 31")
    private Integer payrollEnablementDate; // Day of month (e.g., 1 for 1st of month)

    @NotNull(message = "Freeze after days is required")
    @DecimalMin(value = "1", message = "Freeze after days must be at least 1")
    private Integer freezeAfterDays = 15;

    private String description;
} 