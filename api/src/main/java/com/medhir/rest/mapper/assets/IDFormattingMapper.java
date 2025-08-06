package com.medhir.rest.mapper.assets;

import com.medhir.rest.model.assets.IDFormatting;
import com.medhir.rest.dto.assets.IDFormattingDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface IDFormattingMapper {
    
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "formattingRuleId", ignore = true)
    @Mapping(target = "currentNumber", source = "startNumber")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    IDFormatting toEntity(IDFormattingDTO dto);
    
    @Mapping(target = "idFormattingId", source = "formattingRuleId")
    IDFormattingDTO toDTO(IDFormatting entity);
    
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "formattingRuleId", ignore = true)
    @Mapping(target = "currentNumber", ignore = true) // Don't update currentNumber when updating format
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromDTO(IDFormattingDTO dto, @MappingTarget IDFormatting entity);
} 