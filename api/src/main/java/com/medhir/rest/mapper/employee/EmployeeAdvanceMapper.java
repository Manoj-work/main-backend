package com.medhir.rest.mapper.employee;

import com.medhir.rest.dto.employee.EmployeeAdvanceRequestDTO;
import com.medhir.rest.dto.employee.EmployeeAdvanceResponseDTO;
import com.medhir.rest.model.employee.EmployeeAdvance;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper(componentModel = "spring")
public interface EmployeeAdvanceMapper {

    EmployeeAdvanceMapper INSTANCE = Mappers.getMapper(EmployeeAdvanceMapper.class);

    /**
     * Convert EmployeeAdvance model to EmployeeAdvanceResponseDTO
     */
    EmployeeAdvanceResponseDTO toDTO(EmployeeAdvance model);

    /**
     * Convert EmployeeAdvanceRequestDTO to EmployeeAdvance model
     * Note: oldAdvance and balanceForNextMonth are calculated in service, not mapped from DTO
     */
    @Mapping(target = "id", expression = "java(EmployeeAdvance.generateId(dto.getEmployeeId(), dto.getYear(), dto.getMonth()))")
    @Mapping(target = "oldAdvance", ignore = true)
    @Mapping(target = "balanceForNextMonth", ignore = true)
    EmployeeAdvance toModel(EmployeeAdvanceRequestDTO dto);

    /**
     * Convert list of EmployeeAdvance models to list of EmployeeAdvanceResponseDTOs
     */
    List<EmployeeAdvanceResponseDTO> toDTOList(List<EmployeeAdvance> models);

    /**
     * Convert list of EmployeeAdvanceRequestDTOs to list of EmployeeAdvance models
     */
    List<EmployeeAdvance> toModelList(List<EmployeeAdvanceRequestDTO> dtos);
}
