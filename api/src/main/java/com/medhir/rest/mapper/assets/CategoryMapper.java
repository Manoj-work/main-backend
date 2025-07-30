package com.medhir.rest.mapper.assets;

import com.medhir.rest.model.assets.Category;
import com.medhir.rest.dto.assets.CategoryDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CategoryMapper {
    
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categoryId", ignore = true)
    Category toEntity(CategoryDTO dto);
    
    CategoryDTO toDTO(Category category);
    
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categoryId", ignore = true)
    void updateEntityFromDTO(CategoryDTO dto, @MappingTarget Category category);
} 