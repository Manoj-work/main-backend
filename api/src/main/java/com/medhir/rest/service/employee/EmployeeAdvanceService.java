package com.medhir.rest.service.employee;

import com.medhir.rest.dto.employee.EmployeeAdvanceRequestDTO;
import com.medhir.rest.dto.employee.EmployeeAdvanceResponseDTO;

import java.util.List;

public interface EmployeeAdvanceService {

    EmployeeAdvanceResponseDTO createAdvance(EmployeeAdvanceRequestDTO requestDTO);

    EmployeeAdvanceResponseDTO updateAdvance(EmployeeAdvanceRequestDTO requestDTO);

    List<EmployeeAdvanceResponseDTO> getAllAdvancesForCompanyAndMonth(String companyId, int month, int year);

    EmployeeAdvanceResponseDTO getAdvanceForEmployee(String employeeId, int month, int year);

    boolean advanceExists(String employeeId, int month, int year);
}
