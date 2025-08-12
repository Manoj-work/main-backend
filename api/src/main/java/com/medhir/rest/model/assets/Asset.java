package com.medhir.rest.model.assets;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Map;

/**
 * Represents an Asset in the Asset Management system.
 * Includes core identification, financial, assignment, and dynamic form data.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "assets")
@JsonIgnoreProperties(ignoreUnknown = true)
@CompoundIndexes({
    @CompoundIndex(name = "uniq_company_asset", def = "{ 'companyId': 1, 'assetId': 1 }", unique = true)
})
public class Asset {
    
    @JsonIgnore
    @Id
    private String id;
    
    @Field("assetId")
    private String assetId;
    
    @Field("categoryId")
    private String categoryId;
    
    @Field("subcategoryId")
    private String subcategoryId;
    
    @Field("companyId")
    private String companyId;
    
    @Field("locationId")
    private String locationId;
    
    @Field("statusLabelId")
    private String statusLabelId;
    
    @Field("assignedTo")
    private String assignedTo;
    
    @Field("assignedToTeam")
    private String assignedToTeam;
    
    // Explicit department name storage for clarity; kept alongside legacy assignedToTeam
    @Field("assignedDepartmentName")
    private String assignedDepartmentName;

    // New: store IDs alongside names for assignment
    @Field("assignedDepartmentId")
    private String assignedDepartmentId;

    @Field("assignedEmployeeId")
    private String assignedEmployeeId;

    @Field("assignmentDate")
    private String assignmentDate;
    
    // Fixed financial and purchase data
    @Field("purchaseDate")
    private String purchaseDate;
    
    @Field("purchaseCost")
    private Double purchaseCost;
    
    @Field("vendorId")
    private String vendorId;
    
    @Field("invoiceNumber")
    private String invoiceNumber;
    
    @Field("warrantyExpiry")
    private String warrantyExpiry;
    
    @Field("invoiceScanUrl")
    private String invoiceScanUrl;
    
    @Field("gstRate")
    private Double gstRate;
    
    // Dynamic form data - stored as a map
    @Field("formData")
    @JsonAlias({"formData", "customFormData"})
    private Map<String, Object> formData;
    
    // Legacy custom fields (for backward compatibility)
    @Field("customFields")
    private Map<String, Object> customFields;
    
    // Metadata
    @Field("createdBy")
    private String createdBy;
    
    @Field("updatedBy")
    private String updatedBy;
    
    // Custom form reference
    @Field("customFormId")
    private String customFormId;
    
    /**
     * Constructor for creating assets with dynamic form support
     */
    public Asset(String assetId, String categoryId, String companyId, String createdBy) {
        this.assetId = assetId;
        this.categoryId = categoryId;
        this.companyId = companyId;
        this.createdBy = createdBy;
    }
    
    /**
     * Get fixed data as a map
     */
    public Map<String, Object> getFixedDataAsMap() {
        Map<String, Object> fixedData = new java.util.HashMap<>();
        fixedData.put("purchaseDate", purchaseDate);
        fixedData.put("invoiceNumber", invoiceNumber);
        fixedData.put("purchaseCost", purchaseCost);
        fixedData.put("gstRate", gstRate);
        fixedData.put("warrantyExpiry", warrantyExpiry);
        fixedData.put("invoiceScanUrl", invoiceScanUrl);
        return fixedData;
    }
    
    /**
     * Set fixed data from a map
     */
    public void setFixedDataFromMap(Map<String, Object> fixedData) {
        if (fixedData != null) {
            this.purchaseDate = (String) fixedData.get("purchaseDate");
            this.invoiceNumber = (String) fixedData.get("invoiceNumber");
            this.purchaseCost = (Double) fixedData.get("purchaseCost");
            this.gstRate = (Double) fixedData.get("gstRate");
            this.warrantyExpiry = (String) fixedData.get("warrantyExpiry");
            this.invoiceScanUrl = (String) fixedData.get("invoiceScanUrl");
        }
    }
} 