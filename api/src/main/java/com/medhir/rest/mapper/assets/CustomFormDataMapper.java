package com.medhir.rest.mapper.assets;

import com.medhir.rest.model.assets.CustomForm.CustomFormData;
import com.medhir.rest.dto.assets.CustomFormDataDTO;
import org.springframework.stereotype.Component;

@Component
public class CustomFormDataMapper {
    
    public CustomFormData toEntity(CustomFormDataDTO dto) {
        if (dto == null) {
            return null;
        }
        
        CustomFormData entity = new CustomFormData();
        entity.setId(dto.getId());
        entity.setFormId(dto.getFormId());
        entity.setAssetId(dto.getAssetId());
        entity.setFieldData(dto.getFieldData());
        entity.setFileData(dto.getFileData());
        entity.setCreatedBy(dto.getCreatedBy());
        entity.setCreatedAt(dto.getCreatedAt());
        entity.setUpdatedAt(dto.getUpdatedAt());
        
        return entity;
    }
    
    public CustomFormDataDTO toDTO(CustomFormData entity) {
        if (entity == null) {
            return null;
        }
        
        CustomFormDataDTO dto = new CustomFormDataDTO();
        dto.setId(entity.getId());
        dto.setFormId(entity.getFormId());
        dto.setAssetId(entity.getAssetId());
        dto.setFieldData(entity.getFieldData());
        dto.setFileData(entity.getFileData());
        dto.setCreatedBy(entity.getCreatedBy());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        
        return dto;
    }
    
    public void updateEntityFromDTO(CustomFormDataDTO dto, CustomFormData entity) {
        if (dto == null || entity == null) {
            return;
        }
        
        entity.setFormId(dto.getFormId());
        entity.setAssetId(dto.getAssetId());
        entity.setFieldData(dto.getFieldData());
        entity.setFileData(dto.getFileData());
        entity.setCreatedBy(dto.getCreatedBy());
        entity.setUpdatedAt(dto.getUpdatedAt());
    }
} 