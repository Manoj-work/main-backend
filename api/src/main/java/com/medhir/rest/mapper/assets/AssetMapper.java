package com.medhir.rest.mapper.assets;

import com.medhir.rest.model.assets.Asset;
import com.medhir.rest.dto.assets.AssetDTO;
import com.medhir.rest.dto.assets.AssetResponseDTO;
import com.medhir.rest.dto.assets.CategoryGetDTO;
import com.medhir.rest.dto.assets.LocationGetDTO;
import com.medhir.rest.dto.assets.StatusLabelGetDTO;
import com.medhir.rest.dto.assets.CustomFormDataDTO;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

@Component
public class AssetMapper {
    
    public AssetDTO toDTO(Asset asset) {
        if (asset == null) {
            return null;
        }
        
        AssetDTO dto = new AssetDTO();
        dto.setId(asset.getId());
        dto.setAssetId(asset.getAssetId());
        dto.setCategoryId(asset.getCategoryId());
        dto.setSubcategoryId(asset.getSubcategoryId());
        dto.setLocationId(asset.getLocationId());
        dto.setStatusLabelId(asset.getStatusLabelId());
        dto.setAssignedTo(asset.getAssignedTo());
        dto.setPurchaseDate(asset.getPurchaseDate());
        dto.setPurchaseCost(asset.getPurchaseCost());
        dto.setVendorId(asset.getVendorId());
        dto.setInvoiceNumber(asset.getInvoiceNumber());
        dto.setWarrantyExpiry(asset.getWarrantyExpiry());
        dto.setInvoiceScanUrl(asset.getInvoiceScanUrl());
        dto.setCustomFields(asset.getCustomFields());
        dto.setGstRate(asset.getGstRate());
        dto.setAssignedDepartment(asset.getAssignedToTeam());
        dto.setAssignedDepartmentId(asset.getAssignedDepartmentId());
        dto.setAssignedEmployeeId(asset.getAssignedEmployeeId());
        dto.setAssignedDepartmentName(asset.getAssignedDepartmentName());
        dto.setAssignmentDate(asset.getAssignmentDate());
        dto.setFormData(asset.getFormData());
        
        return dto;
    }
    
    public Asset toModel(AssetDTO dto) {
        if (dto == null) {
            return null;
        }
        
        Asset asset = new Asset();
        asset.setId(dto.getId());
        asset.setAssetId(dto.getAssetId());
        asset.setCategoryId(dto.getCategoryId());
        asset.setSubcategoryId(dto.getSubcategoryId());
        asset.setLocationId(dto.getLocationId());
        asset.setStatusLabelId(dto.getStatusLabelId());
        asset.setAssignedTo(dto.getAssignedTo());
        asset.setPurchaseDate(dto.getPurchaseDate());
        asset.setPurchaseCost(dto.getPurchaseCost());
        asset.setVendorId(dto.getVendorId());
        asset.setInvoiceNumber(dto.getInvoiceNumber());
        asset.setWarrantyExpiry(dto.getWarrantyExpiry());
        asset.setInvoiceScanUrl(dto.getInvoiceScanUrl());
        asset.setCustomFields(dto.getCustomFields());
        asset.setGstRate(dto.getGstRate());
        asset.setAssignedToTeam(dto.getAssignedDepartment());
        asset.setAssignedDepartmentId(dto.getAssignedDepartmentId());
        asset.setAssignedEmployeeId(dto.getAssignedEmployeeId());
        asset.setAssignedDepartmentName(dto.getAssignedDepartmentName());
        asset.setAssignmentDate(dto.getAssignmentDate());
        asset.setFormData(dto.getFormData());
        
        return asset;
    }
    
    public AssetResponseDTO toResponseDTO(Asset asset, 
                                        CategoryGetDTO category,
                                        LocationGetDTO location,
                                        StatusLabelGetDTO statusLabel,
                                        List<CustomFormDataDTO> customFormData,
                                        Map<String, Object> validationResult) {
        if (asset == null) {
            return null;
        }
        
        AssetResponseDTO response = new AssetResponseDTO();
        response.setId(asset.getId());
        response.setAssetId(asset.getAssetId());
        response.setCategoryId(asset.getCategoryId());
        response.setSubcategoryId(asset.getSubcategoryId());
        response.setLocationId(asset.getLocationId());
        response.setStatusLabelId(asset.getStatusLabelId());
        response.setAssignedTo(asset.getAssignedTo());
        response.setPurchaseDate(asset.getPurchaseDate());
        response.setPurchaseCost(asset.getPurchaseCost());
        response.setVendorId(asset.getVendorId());
        response.setInvoiceNumber(asset.getInvoiceNumber());
        response.setWarrantyExpiry(asset.getWarrantyExpiry());
        response.setInvoiceScanUrl(asset.getInvoiceScanUrl());
        response.setCustomFields(asset.getCustomFields());
        response.setGstRate(asset.getGstRate());
        response.setAssignedDepartment(asset.getAssignedToTeam());
        response.setAssignedDepartmentId(asset.getAssignedDepartmentId());
        response.setAssignedEmployeeId(asset.getAssignedEmployeeId());
        response.setAssignedDepartmentName(asset.getAssignedDepartmentName());
        response.setAssignmentDate(asset.getAssignmentDate());
        response.setFormData(asset.getFormData());
        
        // Related data
        response.setCategory(category);
        response.setLocation(location);
        response.setStatusLabel(statusLabel);
        response.setCustomFormData(customFormData);
        
        // Validation results
        if (validationResult != null) {
            response.setIsValid((Boolean) validationResult.get("valid"));
            response.setValidationErrors((List<String>) validationResult.get("errors"));
            response.setValidationWarnings((List<String>) validationResult.get("warnings"));
        }
        
        return response;
    }
    
    public List<AssetDTO> toDTOList(List<Asset> assets) {
        if (assets == null) {
            return new ArrayList<>();
        }
        
        List<AssetDTO> dtos = new ArrayList<>();
        for (Asset asset : assets) {
            dtos.add(toDTO(asset));
        }
        return dtos;
    }
    
    public List<AssetResponseDTO> toResponseDTOList(List<Asset> assets,
                                                   Map<String, CategoryGetDTO> categories,
                                                   Map<String, LocationGetDTO> locations,
                                                   Map<String, StatusLabelGetDTO> statusLabels) {
        if (assets == null) {
            return new ArrayList<>();
        }
        
        List<AssetResponseDTO> responses = new ArrayList<>();
        for (Asset asset : assets) {
            CategoryGetDTO category = categories != null ? categories.get(asset.getCategoryId()) : null;
            LocationGetDTO location = locations != null ? locations.get(asset.getLocationId()) : null;
            StatusLabelGetDTO statusLabel = statusLabels != null ? statusLabels.get(asset.getStatusLabelId()) : null;
            
            responses.add(toResponseDTO(asset, category, location, statusLabel, null, null));
        }
        return responses;
    }
} 