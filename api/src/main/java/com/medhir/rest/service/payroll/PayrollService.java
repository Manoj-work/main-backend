package com.medhir.rest.service.payroll;

import com.medhir.rest.dto.payroll.PayrollGenerationResponseDTO;
import com.medhir.rest.dto.payroll.PayrollRequestDTO;
import com.medhir.rest.dto.payroll.PayrollResponseDTO;

import java.util.List;

public interface PayrollService {
    PayrollGenerationResponseDTO generatePayroll(PayrollRequestDTO requestDTO);
    List<PayrollResponseDTO> getPayrolls(String companyId, int year, int month);
}
