package com.medhir.rest.dto.payroll;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PayrollResponseDTO {
    private String employeeId;
    private int year;
    private int month;
    private float paidDays;
    private float lossOfPayDays;
    private int daysInMonth;
    private int monthlyCTC;
    
    // Per month amounts
    private int basicPerMonth;
    private int hraPerMonth;
    private int employerPFPerMonth;
    private int employeePFPerMonth;
    private int otherAllowancesPerMonth;
    
    // This month amounts (pro-rated)
    private int basicThisMonth;
    private int hraThisMonth;
    private int employerPFThisMonth;
    private int employeePFThisMonth;
    private int otherAllowancesThisMonth;
    private int thisMonthSalary;
    
    private int phoneReimbursementPerMonth;
    private int fuelReimbursementPerMonth;
    private int phoneReimbursementThisMonth;
    private int fuelReimbursementThisMonth;
    private int arrears;
    
    // Total earnings fields
    private int totalEarningsPerMonth;
    private int totalEarningsThisMonth;
    
    private int professionalTax;
    private int employerPFDeduction;
    private int employeePFDeduction;
    private int advanceAdjusted;
    private int otherDeductions;
    private int salaryAdvanceBalance;
    private int netPay;
}
