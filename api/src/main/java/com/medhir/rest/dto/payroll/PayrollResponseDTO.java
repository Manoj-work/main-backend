package com.medhir.rest.dto.payroll;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PayrollResponseDTO {
    private String employeeId;
    private int year;
    private int month;
    private double paidDays;
    private double monthlyCTC;
    
    // Per month amounts
    private double basicPerMonth;
    private double hraPerMonth;
    private double employerPFPerMonth;
    private double employeePFPerMonth;
    private double otherAllowancesPerMonth;
    
    // This month amounts (pro-rated)
    private double basicThisMonth;
    private double hraThisMonth;
    private double employerPFThisMonth;
    private double employeePFThisMonth;
    private double otherAllowancesThisMonth;
    private double thisMonthSalary;
    
    private double phoneReimbursement;
    private double fuelReimbursement;
    private double arrears;
    private double professionalTax;
    private double employerPFDeduction;
    private double employeePFDeduction;
    private double advanceAdjusted;
    private double otherDeductions;
    private double netPay;
}
