package com.medhir.rest.mapper.assets;

import com.medhir.rest.model.assets.Location;
import com.medhir.rest.dto.assets.LocationDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface LocationMapper {
    
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "locationId", ignore = true)
    Location toEntity(LocationDTO dto);
    
    LocationDTO toDTO(Location location);
    
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "locationId", ignore = true)
    void updateEntityFromDTO(LocationDTO dto, @MappingTarget Location location);
} 