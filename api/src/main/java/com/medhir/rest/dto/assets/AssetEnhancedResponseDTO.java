package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Enhanced response DTO for assets with both fixed and dynamic form data
 * This provides a complete view of the asset including category-specific form data
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssetEnhancedResponseDTO {
    
    // Asset identification
    private String assetId;
    
    // Category and company information
    private String categoryId;
    private String categoryName;
    private String subcategoryId;
    private String subcategoryName;
    private String companyId;
    
    // Location and assignment
    private String locationId;
    private String location;
    private String statusLabelId;
    private String statusLabelName;
    private String assignedTo;
    private String assignedDepartment;
    private String assignmentDate;
    
    // Fixed financial and purchase data (human-readable labels)
    private Map<String, Object> fixedData;
    
    // Dynamic form data (category-specific fields)
    private Map<String, Object> formData;
    
    // Metadata
    private String createdBy;
    private String updatedBy;
    private String createdAt;
    private String updatedAt;
    
    // Custom form information
    private String customFormId;
    private String customFormName;
    private Map<String, Object> customFormStructure;
    
    /**
     * Create a response with fixed data using human-readable labels
     */
    public static AssetEnhancedResponseDTO createWithFixedData(
            String assetId, 
            String categoryId, 
            String categoryName,
            String subcategoryId,
            String subcategoryName,
            String companyId,
            String location,
            Map<String, Object> fixedData,
            Map<String, Object> formData) {
        
        AssetEnhancedResponseDTO response = new AssetEnhancedResponseDTO();
        response.setAssetId(assetId);
        response.setCategoryId(categoryId);
        response.setCategoryName(categoryName);
        response.setSubcategoryId(subcategoryId);
        response.setSubcategoryName(subcategoryName);
        response.setCompanyId(companyId);
        response.setLocation(location);
        response.setFixedData(fixedData);
        response.setFormData(formData);
        
        return response;
    }
    
    /**
     * Add fixed data with human-readable labels
     */
    public void addFixedData(String key, Object value) {
        if (fixedData == null) {
            fixedData = new java.util.HashMap<>();
        }
        fixedData.put(key, value);
    }
    
    /**
     * Add form data
     */
    public void addFormData(String key, Object value) {
        if (formData == null) {
            formData = new java.util.HashMap<>();
        }
        formData.put(key, value);
    }
    
    /**
     * Get complete asset data as a single map
     */
    public Map<String, Object> getCompleteAssetData() {
        Map<String, Object> completeData = new java.util.HashMap<>();
        
        // Basic asset info
        completeData.put("assetId", assetId);
        completeData.put("categoryId", categoryId);
        completeData.put("categoryName", categoryName);
        completeData.put("subcategoryId", subcategoryId);
        completeData.put("subcategoryName", subcategoryName);
        completeData.put("companyId", companyId);
        completeData.put("location", location);
        completeData.put("statusLabelId", statusLabelId);
        completeData.put("statusLabelName", statusLabelName);
        completeData.put("assignedTo", assignedTo);
        completeData.put("assignedDepartment", assignedDepartment);
        completeData.put("assignmentDate", assignmentDate);
        
        // Fixed and form data
        if (fixedData != null) {
            completeData.put("fixedData", fixedData);
        }
        if (formData != null) {
            completeData.put("formData", formData);
        }
        
        return completeData;
    }
} 