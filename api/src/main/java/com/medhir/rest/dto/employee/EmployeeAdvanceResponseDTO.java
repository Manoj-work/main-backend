package com.medhir.rest.dto.employee;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeAdvanceResponseDTO {

    private String id;
    private String companyId;
    private String employeeId;
    private int month;
    private int year;
    private float oldAdvance;
    private float thisMonthAdvance;
    private float deductedThisMonth;
    private float balanceForNextMonth;
}
