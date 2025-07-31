package com.medhir.rest.dto.payroll;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class PayrollRequestDTO {
    @NotBlank
    private String companyId;
    @NotNull
    private Integer year;
    @NotNull private Integer month;
    @NotEmpty
    private List<String> employeeIds;
}
