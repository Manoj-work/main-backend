package com.medhir.rest.service.payroll;

import com.medhir.rest.dto.payroll.PayrollGenerationResponseDTO;
import com.medhir.rest.dto.payroll.PayrollRequestDTO;
import com.medhir.rest.dto.payroll.PayrollResponseDTO;
import com.medhir.rest.dto.payroll.PayslipResponseDTO;
import com.medhir.rest.dto.payroll.SendPayslipsRequestDTO;
import com.medhir.rest.dto.payroll.SendPayslipsResponseDTO;
import com.medhir.rest.dto.payroll.PayslipMonthYearDTO;

import java.util.List;

public interface PayrollService {
    PayrollGenerationResponseDTO generatePayroll(PayrollRequestDTO requestDTO);
    List<PayrollResponseDTO> getPayrolls(String companyId, int year, int month, String requesterEmployeeId, List<String> requesterRoles);
    
    // New methods for payslip management
    SendPayslipsResponseDTO setSendPayslipsFlag(SendPayslipsRequestDTO requestDTO);
    PayslipResponseDTO getPayslipByEmployeeId(String employeeId, int year, int month);
    
    // New method to get sent payslip months and years for an employee
    List<PayslipMonthYearDTO> getSentPayslipMonths(String employeeId);
}
