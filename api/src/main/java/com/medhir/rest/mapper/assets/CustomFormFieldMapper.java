package com.medhir.rest.mapper.assets;

import com.medhir.rest.model.assets.CustomForm.CustomFormField;
import com.medhir.rest.dto.assets.CustomFormFieldDTO;
import org.springframework.stereotype.Component;

@Component
public class CustomFormFieldMapper {
    
    public CustomFormField toEntity(CustomFormFieldDTO dto) {
        if (dto == null) {
            return null;
        }
        
        CustomFormField entity = new CustomFormField();
        entity.setId(dto.getId());
        entity.setFieldName(dto.getFieldName());
        entity.setFieldType(dto.getFieldType());
        entity.setFieldLabel(dto.getFieldLabel());
        entity.setRequired(dto.isRequired());
        entity.setDefaultValue(dto.getDefaultValue());
        entity.setFieldOrder(dto.getFieldOrder());
        entity.setActive(dto.isActive());
        
        return entity;
    }
    
    public CustomFormFieldDTO toDTO(CustomFormField entity) {
        if (entity == null) {
            return null;
        }
        
        CustomFormFieldDTO dto = new CustomFormFieldDTO();
        dto.setId(entity.getId());
        dto.setFieldName(entity.getFieldName());
        dto.setFieldType(entity.getFieldType());
        dto.setFieldLabel(entity.getFieldLabel());
        dto.setRequired(entity.isRequired());
        dto.setDefaultValue(entity.getDefaultValue());
        dto.setFieldOrder(entity.getFieldOrder());
        dto.setActive(entity.isActive());
        
        return dto;
    }
    
    public void updateEntityFromDTO(CustomFormFieldDTO dto, CustomFormField entity) {
        if (dto == null || entity == null) {
            return;
        }
        
        entity.setFieldName(dto.getFieldName());
        entity.setFieldType(dto.getFieldType());
        entity.setFieldLabel(dto.getFieldLabel());
        entity.setRequired(dto.isRequired());
        entity.setDefaultValue(dto.getDefaultValue());
        entity.setFieldOrder(dto.getFieldOrder());
        entity.setActive(dto.isActive());
    }
} 