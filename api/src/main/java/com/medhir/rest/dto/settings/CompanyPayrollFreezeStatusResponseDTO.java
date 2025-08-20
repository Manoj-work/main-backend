package com.medhir.rest.dto.settings;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanyPayrollFreezeStatusResponseDTO {

    private String id;
    private String companyId;
    private Map<Integer, Map<Integer, Boolean>> freezeStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
