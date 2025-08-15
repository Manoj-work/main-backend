package com.medhir.rest.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArrearsResponseDTO {

    private String id;
    private String employeeId;
    private String companyId;
    private Integer month;
    private Integer year;
    private Float arrearsPaid;
    private Float arrearsDeducted;
}
