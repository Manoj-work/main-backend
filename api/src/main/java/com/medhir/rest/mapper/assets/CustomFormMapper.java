package com.medhir.rest.mapper.assets;

import com.medhir.rest.model.assets.CustomForm;
import com.medhir.rest.dto.assets.CustomFormDTO;
import com.medhir.rest.dto.assets.CustomFormResponseDTO;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
public class CustomFormMapper {
    
    private final CustomFormFieldMapper fieldMapper;
    
    public CustomFormMapper(CustomFormFieldMapper fieldMapper) {
        this.fieldMapper = fieldMapper;
    }
    
    public CustomForm toEntity(CustomFormDTO dto) {
        if (dto == null) {
            return null;
        }
        
        CustomForm entity = new CustomForm();
        entity.setId(dto.getId());
        entity.setFormId(dto.getFormId());
        entity.setName(dto.getName());
        entity.setCompanyId(dto.getCompanyId());
        entity.setAssignedCategoryId(dto.getAssignedCategoryId());
        entity.setAssignedSubCategoryId(dto.getAssignedSubCategoryId());
        entity.setActive(dto.isActive());
        
        if (dto.getFields() != null) {
            entity.setFields(dto.getFields().stream()
                .map(fieldMapper::toEntity)
                .collect(Collectors.toList()));
        }
        
        return entity;
    }
    
    public CustomFormDTO toDTO(CustomForm entity) {
        if (entity == null) {
            return null;
        }
        
        CustomFormDTO dto = new CustomFormDTO();
        dto.setId(entity.getId());
        dto.setFormId(entity.getFormId());
        dto.setName(entity.getName());
        dto.setCompanyId(entity.getCompanyId());
        dto.setAssignedCategoryId(entity.getAssignedCategoryId());
        dto.setAssignedSubCategoryId(entity.getAssignedSubCategoryId());
        dto.setActive(entity.isActive());
        
        if (entity.getFields() != null) {
            dto.setFields(entity.getFields().stream()
                .map(fieldMapper::toDTO)
                .collect(Collectors.toList()));
        }
        
        return dto;
    }
    
    public CustomFormResponseDTO toResponseDTO(CustomForm entity) {
        if (entity == null) {
            return null;
        }
        
        CustomFormResponseDTO responseDTO = new CustomFormResponseDTO();
        responseDTO.setId(entity.getId());
        responseDTO.setFormId(entity.getFormId());
        responseDTO.setCompanyId(entity.getCompanyId());
        responseDTO.setName(entity.getName());
        responseDTO.setAssignedCategoryId(entity.getAssignedCategoryId());
        responseDTO.setAssignedSubCategoryId(entity.getAssignedSubCategoryId());
        responseDTO.setCreatedAt(entity.getCreatedAt());
        responseDTO.setUpdatedAt(entity.getUpdatedAt());
        
        if (entity.getFields() != null) {
            responseDTO.setFields(entity.getFields().stream()
                .map(fieldMapper::toDTO)
                .collect(Collectors.toList()));
        }
        
        return responseDTO;
    }
    
    public void updateEntityFromDTO(CustomFormDTO dto, CustomForm entity) {
        if (dto == null || entity == null) {
            return;
        }
        
        entity.setName(dto.getName());
        entity.setCompanyId(dto.getCompanyId());
        entity.setAssignedCategoryId(dto.getAssignedCategoryId());
        entity.setAssignedSubCategoryId(dto.getAssignedSubCategoryId());
        entity.setActive(dto.isActive());
        
        if (dto.getFields() != null) {
            entity.setFields(dto.getFields().stream()
                .map(fieldMapper::toEntity)
                .collect(Collectors.toList()));
        }
    }
} 