package com.medhir.rest.dto.payroll;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PayrollRequestDTO {
    @NotBlank
    private String companyId;
    @NotNull
    private Integer year;
    @NotNull 
    private Integer month;
}
