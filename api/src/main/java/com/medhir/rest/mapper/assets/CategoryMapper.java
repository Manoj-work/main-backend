package com.medhir.rest.mapper.assets;

import com.medhir.rest.model.assets.Category;
import com.medhir.rest.dto.assets.CategoryDTO;
import com.medhir.rest.dto.assets.CategoryGetDTO;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {
    
    public Category toEntity(CategoryDTO dto) {
        if (dto == null) {
            return null;
        }
        
        Category entity = new Category();
        entity.setName(dto.getName());
        entity.setIsActive(dto.getIsActive() != null ? dto.getIsActive() : true);
        
        return entity;
    }
    
    public CategoryDTO toDTO(Category category) {
        if (category == null) {
            return null;
        }
        
        CategoryDTO dto = new CategoryDTO();
        dto.setCategoryId(category.getCategoryId());
        dto.setCompanyId(category.getCompanyId());
        dto.setName(category.getName());
        dto.setCategoryCode(category.getCategoryCode());
        dto.setIsActive(category.getIsActive());
        dto.setCreatedBy(category.getCreatedBy());
        dto.setUpdatedBy(category.getUpdatedBy());
        
        return dto;
    }
    
    public void updateEntityFromDTO(CategoryDTO dto, Category category) {
        if (dto == null || category == null) {
            return;
        }
        
        category.setName(dto.getName());
        if (dto.getIsActive() != null) {
            category.setIsActive(dto.getIsActive());
        }
    }
    
    public CategoryGetDTO toGetDTO(Category category) {
        if (category == null) {
            return null;
        }
        
        CategoryGetDTO dto = new CategoryGetDTO();
        dto.setCategoryId(category.getCategoryId());
        dto.setCompanyId(category.getCompanyId());
        dto.setName(category.getName());
        dto.setCategoryCode(category.getCategoryCode());
        dto.setIsActive(category.getIsActive());
        dto.setCreatedBy(category.getCreatedBy());
        dto.setUpdatedBy(category.getUpdatedBy());
        
        return dto;
    }
} 