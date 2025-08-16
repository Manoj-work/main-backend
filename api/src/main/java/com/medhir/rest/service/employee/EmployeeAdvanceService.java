package com.medhir.rest.service.employee;

import com.medhir.rest.dto.employee.EmployeeAdvanceRequestDTO;
import com.medhir.rest.dto.employee.EmployeeAdvanceResponseDTO;

import java.util.List;

public interface EmployeeAdvanceService {

    /**
     * Create or update advance details for an employee for a specific month and year
     * If advance exists, it will update only the provided fields
     * If advance doesn't exist, it will create a new one
     */
    EmployeeAdvanceResponseDTO createOrUpdateAdvance(EmployeeAdvanceRequestDTO requestDTO);

    List<EmployeeAdvanceResponseDTO> getAllAdvancesForCompanyAndMonth(String companyId, int month, int year);

    EmployeeAdvanceResponseDTO getAdvanceForEmployee(String employeeId, int month, int year);

    boolean advanceExists(String employeeId, int month, int year);
}
