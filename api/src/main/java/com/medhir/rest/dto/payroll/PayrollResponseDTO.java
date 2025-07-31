package com.medhir.rest.dto.payroll;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PayrollResponseDTO {
    private String employeeId;
    private int year;
    private int month;
    private int paidDays;
    private double monthlyCTC;
    private double basic;
    private double hra;
    private double employerPF;
    private double employeePF;
    private double otherAllowances;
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
