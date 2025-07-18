package com.medhir.rest.sales.dto.pipeline;

import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReorderPipelineStageRequest {
    private String stageId;
    @Min(value = 0, message = "New order index must be non-negative")
    private int newOrderIndex;
} 