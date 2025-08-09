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

    private int phoneReimbursement;
    private int fuelReimbursement;
    private int arrears;

    private int professionalTax;
    private int employerPFDeduction;
    private int employeePFDeduction;
    private int advanceAdjusted;
    private int otherDeductions;

    private int netPay;
}
