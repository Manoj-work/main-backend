// CompanyDashboardDTO.java
package com.medhir.rest.dto.sales;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompanyDashboardDTO {
    private String avgDurationTime;
    private String conversionRate;
    private Double avgDealValue;
    private String avgSalesCycle;
    private Double revenueWon;
    private Integer dealsWon;
    private List<PipelineStageDTO> salesPipelineFunnel;
    private List<EmployeePerformanceDTO> employees;
}