// EmployeePerformanceDTO.java
package com.medhir.rest.dto.sales;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmployeePerformanceDTO {
    private String salesRep;
    private Integer dealsWon;
    private Double avgDealValue;
    private Double revenueWon;
}