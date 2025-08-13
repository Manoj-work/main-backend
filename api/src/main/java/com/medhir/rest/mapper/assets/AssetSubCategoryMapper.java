package com.medhir.rest.mapper.assets;

import com.medhir.rest.model.assets.Category.AssetSubCategory;
import com.medhir.rest.dto.assets.AssetSubCategoryDTO;
import org.springframework.stereotype.Component;

@Component
public class AssetSubCategoryMapper {
    
    public AssetSubCategory toEntity(AssetSubCategoryDTO dto) {
        if (dto == null) {
            return null;
        }
        
        AssetSubCategory entity = new AssetSubCategory();
        entity.setId(dto.getId());
        entity.setSubCategoryId(dto.getSubCategoryId());
        entity.setCategoryId(dto.getCategoryId());
        entity.setName(dto.getName());
        if (dto.getPrefix() != null) {
            entity.setPrefix(dto.getPrefix());
        }
        entity.setIsActive(dto.getIsActive());
        entity.setCreatedBy(dto.getCreatedBy());
        entity.setUpdatedBy(dto.getUpdatedBy());
        if (dto.getSuffix() != null) {
            entity.setSuffix(dto.getSuffix());
        }
        
        return entity;
    }
    
    public AssetSubCategoryDTO toDTO(AssetSubCategory entity) {
        if (entity == null) {
            return null;
        }
        
        AssetSubCategoryDTO dto = new AssetSubCategoryDTO();
        dto.setId(entity.getId());
        dto.setSubCategoryId(entity.getSubCategoryId());
        dto.setCategoryId(entity.getCategoryId());
        dto.setName(entity.getName());
        dto.setPrefix(entity.getPrefix());
        dto.setIsActive(entity.getIsActive());
        dto.setCreatedBy(entity.getCreatedBy());
        dto.setUpdatedBy(entity.getUpdatedBy());
        dto.setSuffix(entity.getSuffix());
        
        return dto;
    }
    
    public void updateEntityFromDTO(AssetSubCategoryDTO dto, AssetSubCategory entity) {
        if (dto == null || entity == null) {
            return;
        }
        
        entity.setName(dto.getName());
        if (dto.getPrefix() != null) {
            entity.setPrefix(dto.getPrefix());
        }
        entity.setIsActive(dto.getIsActive());
        entity.setUpdatedBy(dto.getUpdatedBy());
        if (dto.getSuffix() != null) {
            int bounded = Math.max(1, Math.min(9999, dto.getSuffix()));
            entity.setSuffix(bounded);
        }

    }
} 