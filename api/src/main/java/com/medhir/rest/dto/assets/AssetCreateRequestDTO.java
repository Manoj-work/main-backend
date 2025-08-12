package com.medhir.rest.dto.assets;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Pattern;

import java.util.Map;

/**
 * DTO for creating assets with dynamic form support
 * Supports both fixed fields and dynamic form data based on category
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AssetCreateRequestDTO {
    
    // Company and category information
    @NotBlank(message = "Company ID is required")
    private String companyId;
    
    @NotBlank(message = "Category ID is required")
    private String categoryId;
    
    private String subcategoryId;
    
    // Asset identification
    @NotBlank(message = "Asset ID is required")
    @Size(max = 100, message = "Asset ID must not exceed 100 characters")
    private String assetId;
    
    // Location and assignment
    private String locationId;
    private String location; // Human readable location name
    
    private String statusLabelId;
    private String assignedTo;
    @JsonAlias({"assignedToTeam"})
    private String assignedDepartment;
    private String assignedDepartmentId;
    private String assignedEmployeeId;
    private String assignedDepartmentName;
    
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Assignment date must be in YYYY-MM-DD format")
    private String assignmentDate;
    
    // Fixed financial and purchase data
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Purchase date must be in YYYY-MM-DD format")
    private String purchaseDate;
    
    @Min(value = 0, message = "Purchase cost must be non-negative")
    private Double purchaseCost;
    
    @Size(max = 100, message = "Invoice number must not exceed 100 characters")
    private String invoiceNumber;
    
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Warranty expiry must be in YYYY-MM-DD format")
    private String warrantyExpiryDate;
    
    private String vendorId;
    private String invoiceScanUrl;
    
    // Tax information
    @Min(value = 0, message = "GST rate must be non-negative")
    @Max(value = 100, message = "GST rate cannot exceed 100%")
    private Double gstRate;
    
    // Dynamic form data - this will be populated based on the category's custom form
    @JsonAlias({"formData", "customFormData"})
    private Map<String, Object> formData;
    
    // Metadata
    private String createdBy;
    private String updatedBy;
    
    // Validation flags
    private Boolean skipValidation = false;
    private Map<String, Object> validationContext;
    
    /**
     * Get fixed data as a map for easy processing
     */
    public Map<String, Object> getFixedData() {
        Map<String, Object> fixedData = new java.util.HashMap<>();
        fixedData.put("purchaseDate", purchaseDate);
        fixedData.put("invoiceNumber", invoiceNumber);
        fixedData.put("purchaseCost", purchaseCost);
        fixedData.put("gstRate", gstRate);
        fixedData.put("warrantyExpiryDate", warrantyExpiryDate);
        fixedData.put("invoiceScanUrl", invoiceScanUrl);
        return fixedData;
    }
    
    /**
     * Set fixed data from a map
     */
    public void setFixedData(Map<String, Object> fixedData) {
        if (fixedData != null) {
            this.purchaseDate = (String) fixedData.get("purchaseDate");
            this.invoiceNumber = (String) fixedData.get("invoiceNumber");
            this.purchaseCost = (Double) fixedData.get("purchaseCost");
            this.gstRate = (Double) fixedData.get("gstRate");
            this.warrantyExpiryDate = (String) fixedData.get("warrantyExpiryDate");
            this.invoiceScanUrl = (String) fixedData.get("invoiceScanUrl");
        }
    }
} 