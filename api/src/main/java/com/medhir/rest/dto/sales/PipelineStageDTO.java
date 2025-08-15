// PipelineStageDTO.java
package com.medhir.rest.dto.sales;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PipelineStageDTO {
    private String stageName;
    private Integer count;
}