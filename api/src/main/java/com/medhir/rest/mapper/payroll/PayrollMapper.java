package com.medhir.rest.mapper.payroll;

import com.medhir.rest.dto.payroll.PayrollResponseDTO;
import com.medhir.rest.dto.payroll.PayslipResponseDTO;
import com.medhir.rest.model.payroll.PayrollModel;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PayrollMapper {

    PayrollResponseDTO toDTO(PayrollModel model);

    PayrollModel toModel(PayrollResponseDTO dto); // Optional: for reverse mapping if needed
    
    // New method for payslip mapping
    PayslipResponseDTO toPayslipDTO(PayrollModel model);
}
