package com.medhir.rest.mapper.assets;

import com.medhir.rest.model.assets.StatusLabel;
import com.medhir.rest.dto.assets.StatusLabelDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface StatusLabelMapper {
    
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "statusLabelId", ignore = true)
    StatusLabel toEntity(StatusLabelDTO dto);
    
    StatusLabelDTO toDTO(StatusLabel statusLabel);
    
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "statusLabelId", ignore = true)
    void updateEntityFromDTO(StatusLabelDTO dto, @MappingTarget StatusLabel statusLabel);
} 