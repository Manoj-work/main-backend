// CompanyDashboardDTO.java
package com.medhir.rest.dto.sales;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanyDashboardDTO {
    private String avgDurationTime;
    private String conversionRate;
    private Double avgDealValue;
    private String avgSalesCycle;
    private Double revenueWon;
    private Integer dealsWon;
    private List<PipelineStageDTO> salesPipelineFunnel;
    private List<EmployeePerformanceDTO> employees;
    private Map<String, Object> dateRanges;
}