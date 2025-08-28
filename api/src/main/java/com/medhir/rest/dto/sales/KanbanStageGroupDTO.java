package com.medhir.rest.dto.sales;

import com.medhir.rest.model.sales.FormType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KanbanStageGroupDTO {
    private String stageId;
    private FormType formType;
    private int orderIndex;
    private List<KanbanLeadDTO> leads;
}