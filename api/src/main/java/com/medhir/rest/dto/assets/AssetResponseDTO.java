package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssetResponseDTO {
    
    private String id;
    private String assetId;
    private String categoryId;
    private String subcategoryId;
    private String locationId;
    private String statusLabelId;
    private String assignedTo;
    private String purchaseDate;
    private Double purchaseCost;
    private String vendorId;
    private String invoiceNumber;
    private String warrantyExpiry;
    private String invoiceScanUrl;
    private Map<String, Object> customFields;
    private Double gstRate;
    private String assignedDepartment;
    private String assignedDepartmentId;
    private String assignedEmployeeId;
    private String assignedDepartmentName;
    private String assignmentDate;
    
    // Category information
    private CategoryGetDTO category;
    
    // Location information
    private LocationGetDTO location;
    
    // Status label information
    private StatusLabelGetDTO statusLabel;
    
    // Custom form data
    private List<CustomFormDataDTO> customFormData;
    
    // Dynamic form data
    private Map<String, Object> formData;
    
    // Validation status
    private Boolean isValid;
    private List<String> validationErrors;
    private List<String> validationWarnings;
    
    // Metadata
    private String companyId;
    private String createdBy;
    private String updatedBy;
} 