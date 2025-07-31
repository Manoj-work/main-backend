package com.medhir.rest.model.payroll;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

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
