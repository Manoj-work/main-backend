package com.medhir.rest.model.payroll;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

@Document(collection = "employee_payrolls")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@CompoundIndexes({
        @CompoundIndex(name = "emp_month_idx", def = "{'companyId': 1, 'employeeId': 1, 'year': 1, 'month': 1}")
})
public class PayrollModel {

    @Id
    private String id;

    private String companyId;
    private String employeeId;
    private int year;
    private int month;

    // Employee details for payslip
    private String employeeName;
    private LocalDate dateOfJoining;
    private String panNumber;
    private String uanNumber;
    private String designationName;

    // Leave balance information
    private double leavesTakenInThisMonth;
    private double leavesEarnedInThisMonth;
    private double compOffEarnedInThisMonth;
    private double oldLeaveBalanceFromPreviousMonth;
    private double newLeaveBalance;
        private float lossOfPayDays;
    
    // Days in month for payslip calculation
    private int daysInMonth;
    
    private float paidDays;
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

    private int professionalTax;
    private int employerPFDeduction;
    private int employeePFDeduction;
    private int advanceAdjusted;
    private int otherDeductions;

    private int netPay;
    
    // Flag to indicate if payslip should be sent
    private boolean sendPayslips = false;
}
