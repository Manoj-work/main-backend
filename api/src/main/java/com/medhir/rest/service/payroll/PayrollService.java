package com.medhir.rest.service.payroll;

import com.medhir.rest.dto.payroll.PayrollRequestDTO;
import com.medhir.rest.dto.payroll.PayrollResponseDTO;

import java.util.List;

public interface PayrollService {
    void generatePayroll(PayrollRequestDTO requestDTO);
    List<PayrollResponseDTO> getPayrolls(String companyId, int year, int month, List<String> employeeIds);
}
