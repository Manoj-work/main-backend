package com.medhir.rest.dto.payroll;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayslipMonthYearDTO {
    private int year;
    private int month;
    private String monthName;
} 