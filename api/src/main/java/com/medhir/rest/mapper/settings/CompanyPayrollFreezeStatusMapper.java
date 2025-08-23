package com.medhir.rest.mapper.settings;

import com.medhir.rest.dto.settings.CompanyPayrollFreezeStatusRequestDTO;
import com.medhir.rest.dto.settings.CompanyPayrollFreezeStatusResponseDTO;
import com.medhir.rest.model.settings.CompanyPayrollFreezeStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CompanyPayrollFreezeStatusMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "freezeStatus", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    CompanyPayrollFreezeStatus toModel(CompanyPayrollFreezeStatusRequestDTO dto);

    CompanyPayrollFreezeStatusResponseDTO toResponseDTO(CompanyPayrollFreezeStatus model);
}
