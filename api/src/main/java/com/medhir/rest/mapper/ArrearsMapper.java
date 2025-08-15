package com.medhir.rest.mapper;

import com.medhir.rest.dto.ArrearsRequestDTO;
import com.medhir.rest.dto.ArrearsResponseDTO;
import com.medhir.rest.model.Arrears;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ArrearsMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "arrearsId", ignore = true)
    Arrears toModel(ArrearsRequestDTO dto);

    ArrearsResponseDTO toResponseDTO(Arrears model);

    List<ArrearsResponseDTO> toResponseDTOList(List<Arrears> models);
}
