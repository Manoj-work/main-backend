package com.medhir.Attendance.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Document(collection = "company_payroll_settings")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompanyPayrollSettingsModel {

    @Id
    @JsonIgnore
    private String id;

    private String companyId;
    private String settingsId;
    private Double basicPercentage = 40.0;
    private Double hraPercentage = 40.0;
    private Double employerPfPercentage = 12.0;
    private Double employeePfPercentage = 12.0;
    private Double pfCap = 1800.0;
    private Double professionalTaxThreshold = 25000.0;
    private Double professionalTaxAmountAboveThreshold = 200.0;
    private Double professionalTaxAmountBelowThreshold = 0.0;
    private Integer payrollEnablementDate;
    private Integer freezeAfterDays = 15;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


} 