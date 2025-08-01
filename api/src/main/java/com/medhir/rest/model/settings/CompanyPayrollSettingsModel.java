package com.medhir.rest.model.settings;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "company_payroll_settings")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompanyPayrollSettingsModel {

    @Id
    @JsonIgnore
    private String id;

    @NotBlank(message = "Company ID is required")
    private String companyId;

    @NotBlank(message = "Settings ID is required")
    private String settingsId;

    // Basic salary percentage of monthly CTC
    @NotNull(message = "Basic percentage is required")
    @DecimalMin(value = "0.0", message = "Basic percentage must be at least 0")
    @DecimalMax(value = "100.0", message = "Basic percentage cannot exceed 100")
    private Double basicPercentage = 40.0; // Default 40%

    // HRA percentage of basic salary
    @NotNull(message = "HRA percentage is required")
    @DecimalMin(value = "0.0", message = "HRA percentage must be at least 0")
    @DecimalMax(value = "100.0", message = "HRA percentage cannot exceed 100")
    private Double hraPercentage = 40.0; // Default 40%

    // Employer PF percentage of basic salary
    @NotNull(message = "Employer PF percentage is required")
    @DecimalMin(value = "0.0", message = "Employer PF percentage must be at least 0")
    @DecimalMax(value = "100.0", message = "Employer PF percentage cannot exceed 100")
    private Double employerPfPercentage = 12.0; // Default 12%

    // Employee PF percentage of basic salary
    @NotNull(message = "Employee PF percentage is required")
    @DecimalMin(value = "0.0", message = "Employee PF percentage must be at least 0")
    @DecimalMax(value = "100.0", message = "Employee PF percentage cannot exceed 100")
    private Double employeePfPercentage = 12.0; // Default 12%

    // PF cap amount per month
    @NotNull(message = "PF cap is required")
    @DecimalMin(value = "0.0", message = "PF cap must be at least 0")
    private Double pfCap = 1800.0; // Default ₹1,800

    // Professional tax settings
    private Double professionalTaxThreshold = 25000.0; // Default ₹25,000
    private Double professionalTaxAmountAboveThreshold = 200.0; // Default ₹200
    private Double professionalTaxAmountBelowThreshold = 0.0; // Default ₹0

    // Additional settings
    private String description;
    private Boolean isActive = true;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Helper methods
    public boolean isProfessionalTaxApplicable(Double monthlyCTC) {
        return monthlyCTC != null && monthlyCTC >= professionalTaxThreshold;
    }

    public Double getProfessionalTaxAmount(Double monthlyCTC) {
        return isProfessionalTaxApplicable(monthlyCTC) ? professionalTaxAmountAboveThreshold : professionalTaxAmountBelowThreshold;
    }
} 