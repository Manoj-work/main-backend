package com.medhir.rest.dto.payroll;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayslipResponseDTO {
    
    // Employee Details
    private String employeeId;
    private String employeeName;
    private LocalDate dateOfJoining;
    private String designationName;
    private String panNumber;
    private String uanNumber;
    
    // Payroll Period
    private int year;
    private int month;
    private String companyId;
    
    // Attendance and Leave Summary
    private int daysInMonth;
    private float paidDays;
    private float lossOfPayDays;
    private float leavesTakenInThisMonth;
    private float leavesEarnedInThisMonth;
    private float compOffEarnedInThisMonth;
    private float oldLeaveBalanceFromPreviousMonth;
    private float newLeaveBalance;
    
    // Earnings - Per Month
    private int monthlyCTC;
    private int basicPerMonth;
    private int hraPerMonth;
    private int employerPFPerMonth;
    private int employeePFPerMonth;
    private int otherAllowancesPerMonth;
    
    // Earnings - This Month (Pro-rated)
    private int basicThisMonth;
    private int hraThisMonth;
    private int employerPFThisMonth;
    private int employeePFThisMonth;
    private int otherAllowancesThisMonth;
    private int thisMonthSalary;
    
    // Reimbursements
    private int phoneReimbursementPerMonth;
    private int fuelReimbursementPerMonth;
    private int phoneReimbursementThisMonth;
    private int fuelReimbursementThisMonth;
    
    // Total earnings fields
    private int totalEarningsPerMonth;
    private int totalEarningsThisMonth;
    
    // Deductions
    private int professionalTax;
    private int employerPFDeduction;
    private int employeePFDeduction;
    private int advanceAdjusted;
    private int otherDeductions;
    private int salaryAdvanceBalance;
    
    // Arrears fields
    private int arrearsPaid;
    private int arrearsDeducted;
    
    // Total deductions field
    private int totalDeductions;
    
    // Final Amount
    private int netPay;

} 