package com.medhir.rest.dto.assets;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;

import java.util.Map;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AssetDTO {
    
    private String id;
    
    private String assetId;
    
    @NotBlank(message = "Category ID is required")
    private String categoryId;
    
    private String subcategoryId;
    
    private String locationId;
    
    private String statusLabelId;
    
    @Size(max = 100, message = "Assigned to must not exceed 100 characters")
    private String assignedTo;
    
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Purchase date must be in YYYY-MM-DD format")
    private String purchaseDate;
    
    @Min(value = 0, message = "Purchase cost must be non-negative")
    private Double purchaseCost;
    
    @Size(max = 100, message = "Vendor ID must not exceed 100 characters")
    private String vendorId;
    
    @Size(max = 100, message = "Invoice number must not exceed 100 characters")
    private String invoiceNumber;
    
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Warranty expiry must be in YYYY-MM-DD format")
    @JsonAlias({"warrantyExpiryDate"})
    private String warrantyExpiry;
    
    private String invoiceScanUrl;
    
    // Custom fields for dynamic form data
    private Map<String, Object> customFields;
    
    @Min(value = 0, message = "GST rate must be non-negative")
    @Max(value = 100, message = "GST rate cannot exceed 100%")
    private Double gstRate;
    
    @Size(max = 100, message = "Assigned department must not exceed 100 characters")
    @JsonAlias({"assignedToTeam"})
    private String assignedDepartment;

    // IDs for assignment references
    private String assignedDepartmentId;
    private String assignedEmployeeId;
    private String assignedDepartmentName;
    
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Assignment date must be in YYYY-MM-DD format")
    private String assignmentDate;
    
    // Additional metadata for category and custom form integration
    private String companyId;
    private String createdBy;
    private String updatedBy;
    
    // Dynamic form data
    @JsonAlias({"formData", "customFormData"})
    private Map<String, Object> formData;
    
    // Custom form data
    @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
    @JsonAlias({"customFormData", "customFormDataObject"})
    private List<CustomFormDataDTO> customFormData;
    
    // Validation metadata
    private Boolean skipValidation = false;
    private Map<String, Object> validationContext;
} 