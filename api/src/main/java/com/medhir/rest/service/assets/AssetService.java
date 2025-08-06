package com.medhir.rest.service.assets;

import com.medhir.rest.model.assets.Asset;
import com.medhir.rest.dto.assets.AssetCreateRequestDTO;
import com.medhir.rest.dto.assets.AssetEnhancedResponseDTO;
import com.medhir.rest.repository.assets.AssetRepository;
import com.medhir.rest.utils.MinioService;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.time.LocalDateTime;

@Service
public class AssetService {
    @Autowired
    private AssetRepository assetRepository;
    @Autowired
    private MinioService minioService;
    @Autowired
    private AssetIdGeneratorService assetIdGeneratorService;
    // @Autowired other services for validation (category, location, etc.)

    public List<Asset> getAllAssets() {
        return assetRepository.findAll();
    }

    public Asset getAssetById(String id) {
        Optional<Asset> asset = assetRepository.findById(id);
        if (asset.isPresent()) {
            return asset.get();
        }
        throw new RuntimeException("Asset not found with id: " + id);
    }

    public Asset getAssetByAssetId(String assetId) {
        Optional<Asset> asset = assetRepository.findByAssetId(assetId);
        if (asset.isPresent()) {
            return asset.get();
        }
        throw new RuntimeException("Asset not found with assetId: " + assetId);
    }

    public Asset patchAssetByAssetId(String assetId, Asset updatedAsset, MultipartFile invoiceScan) {
        Asset existingAsset = getAssetByAssetId(assetId);
        return patchAssetInternal(existingAsset, updatedAsset, invoiceScan);
    }

    private Asset patchAssetInternal(Asset existingAsset, Asset updatedAsset, MultipartFile invoiceScan) {
        // Update only non-null fields (partial update)
        if (updatedAsset.getCategoryId() != null) {
            existingAsset.setCategoryId(updatedAsset.getCategoryId());
        }
        if (updatedAsset.getSubcategoryId() != null) {
            existingAsset.setSubcategoryId(updatedAsset.getSubcategoryId());
        }
        if (updatedAsset.getLocationId() != null) {
            existingAsset.setLocationId(updatedAsset.getLocationId());
        }
        if (updatedAsset.getStatusLabelId() != null) {
            existingAsset.setStatusLabelId(updatedAsset.getStatusLabelId());
        }
        if (updatedAsset.getAssignedTo() != null) {
            existingAsset.setAssignedTo(updatedAsset.getAssignedTo());
        }
        if (updatedAsset.getPurchaseDate() != null) {
            existingAsset.setPurchaseDate(updatedAsset.getPurchaseDate());
        }
        if (updatedAsset.getPurchaseCost() != null) {
            existingAsset.setPurchaseCost(updatedAsset.getPurchaseCost());
        }
        if (updatedAsset.getVendorId() != null) {
            existingAsset.setVendorId(updatedAsset.getVendorId());
        }
        if (updatedAsset.getInvoiceNumber() != null) {
            existingAsset.setInvoiceNumber(updatedAsset.getInvoiceNumber());
        }
        if (updatedAsset.getWarrantyExpiry() != null) {
            existingAsset.setWarrantyExpiry(updatedAsset.getWarrantyExpiry());
        }
        if (updatedAsset.getCustomFields() != null) {
            existingAsset.setCustomFields(updatedAsset.getCustomFields());
        }
        if (updatedAsset.getGstRate() != null) {
            existingAsset.setGstRate(updatedAsset.getGstRate());
        }
        if (updatedAsset.getInputTaxCreditEligible() != null) {
            existingAsset.setInputTaxCreditEligible(updatedAsset.getInputTaxCreditEligible());
        }
        
        // Handle invoice scan upload
        if (invoiceScan != null && !invoiceScan.isEmpty()) {
            try {
                String url = minioService.uploadAssetInvoice(invoiceScan, existingAsset.getVendorId());
                existingAsset.setInvoiceScanUrl(url);
            } catch (Exception e) {
                // Log the error but don't fail the asset update
                System.err.println("Failed to upload invoice scan: " + e.getMessage());
                existingAsset.setInvoiceScanUrl("upload_failed_" + System.currentTimeMillis());
            }
        }

        if (updatedAsset.getAssignedToTeam() != null) {
            existingAsset.setAssignedToTeam(updatedAsset.getAssignedToTeam());
        }
        if (updatedAsset.getAssignmentDate() != null) {
            existingAsset.setAssignmentDate(updatedAsset.getAssignmentDate());
        }

        return assetRepository.save(existingAsset);
    }

    public Asset createAsset(Asset asset, MultipartFile invoiceScan) {
        // TODO: Validate category, location, etc.
        
        // Generate asset ID based on category
        if (asset.getCategoryId() != null) {
            String generatedAssetId = assetIdGeneratorService.generateAssetId(asset.getCategoryId());
            asset.setAssetId(generatedAssetId);
        }
        
        if (invoiceScan != null && !invoiceScan.isEmpty()) {
            try {
                String url = minioService.uploadAssetInvoice(invoiceScan, asset.getVendorId());
                asset.setInvoiceScanUrl(url);
            } catch (Exception e) {
                // Log the error but don't fail the asset creation
                System.err.println("Failed to upload invoice scan: " + e.getMessage());
                asset.setInvoiceScanUrl("upload_failed_" + System.currentTimeMillis());
            }
        } else {
            asset.setInvoiceScanUrl(null);
        }
        return assetRepository.save(asset);
    }

    public Asset patchAsset(String id, Asset updatedAsset, MultipartFile invoiceScan) {
        Asset existingAsset = getAssetById(id);
        return patchAssetInternal(existingAsset, updatedAsset, invoiceScan);
    }

    public Asset updateAsset(String id, Asset updatedAsset, MultipartFile invoiceScan) {
        Asset existingAsset = getAssetById(id);
        
        // Update all fields
        existingAsset.setCategoryId(updatedAsset.getCategoryId());
        existingAsset.setSubcategoryId(updatedAsset.getSubcategoryId());
        existingAsset.setLocationId(updatedAsset.getLocationId());
        existingAsset.setStatusLabelId(updatedAsset.getStatusLabelId());
        existingAsset.setAssignedTo(updatedAsset.getAssignedTo());
        existingAsset.setPurchaseDate(updatedAsset.getPurchaseDate());
        existingAsset.setPurchaseCost(updatedAsset.getPurchaseCost());
        existingAsset.setVendorId(updatedAsset.getVendorId());
        existingAsset.setInvoiceNumber(updatedAsset.getInvoiceNumber());
        existingAsset.setWarrantyExpiry(updatedAsset.getWarrantyExpiry());
        existingAsset.setCustomFields(updatedAsset.getCustomFields());
        existingAsset.setGstRate(updatedAsset.getGstRate());
        existingAsset.setInputTaxCreditEligible(updatedAsset.getInputTaxCreditEligible());
        existingAsset.setAssignedToTeam(updatedAsset.getAssignedToTeam());
        existingAsset.setAssignmentDate(updatedAsset.getAssignmentDate());
        
        // Handle invoice scan upload
        if (invoiceScan != null && !invoiceScan.isEmpty()) {
            try {
                String url = minioService.uploadAssetInvoice(invoiceScan, existingAsset.getVendorId());
                existingAsset.setInvoiceScanUrl(url);
            } catch (Exception e) {
                // Log the error but don't fail the asset update
                System.err.println("Failed to upload invoice scan: " + e.getMessage());
                existingAsset.setInvoiceScanUrl("upload_failed_" + System.currentTimeMillis());
            }
        }
        
        return assetRepository.save(existingAsset);
    }

    public void deleteAsset(String id) {
        Asset asset = getAssetById(id); // This will throw exception if not found
        assetRepository.delete(asset);
    }
    
    // New methods for category and custom form integration
    
    public List<Asset> getAssetsByCategory(String categoryId) {
        return assetRepository.findByCategoryId(categoryId);
    }
    
    public Map<String, Object> getAssetWithCustomForms(String assetId) {
        Asset asset = getAssetByAssetId(assetId);
        Map<String, Object> result = new HashMap<>();
        result.put("asset", asset);
        
        // TODO: Integrate with CustomFormService to get form data
        // This would require injecting CustomFormService
        // List<CustomFormData> formData = customFormService.getAllFormDataForAsset(assetId);
        // result.put("customFormData", formData);
        
        return result;
    }
    
    public Asset updateAssetCustomFields(String assetId, Map<String, Object> customFields) {
        Asset asset = getAssetByAssetId(assetId);
        asset.setCustomFields(customFields);
        return assetRepository.save(asset);
    }
    
    public Map<String, Object> validateAsset(String assetId) {
        Asset asset = getAssetByAssetId(assetId);
        Map<String, Object> validationResult = new HashMap<>();
        
        // Basic validation
        if (asset.getAssetId() == null || asset.getAssetId().isEmpty()) {
            validationResult.put("valid", false);
            validationResult.put("errors", List.of("Asset ID is required"));
            return validationResult;
        }
        
        if (asset.getCategoryId() == null || asset.getCategoryId().isEmpty()) {
            validationResult.put("valid", false);
            validationResult.put("errors", List.of("Category ID is required"));
            return validationResult;
        }
        
        // Financial validation
        if (asset.getPurchaseCost() != null && asset.getPurchaseCost() < 0) {
            validationResult.put("valid", false);
            validationResult.put("errors", List.of("Purchase cost cannot be negative"));
            return validationResult;
        }
        
        if (asset.getGstRate() != null && (asset.getGstRate() < 0 || asset.getGstRate() > 100)) {
            validationResult.put("valid", false);
            validationResult.put("errors", List.of("GST rate must be between 0 and 100"));
            return validationResult;
        }
        
        validationResult.put("valid", true);
        validationResult.put("message", "Asset validation passed");
        return validationResult;
    }
    
    // Enhanced methods for dynamic form support
    
    /**
     * Create asset with dynamic form support
     */
    public Asset createAssetWithDynamicForm(AssetCreateRequestDTO requestDTO, MultipartFile invoiceScan) {
        // Validate required fields
        if (requestDTO.getAssetId() == null || requestDTO.getAssetId().trim().isEmpty()) {
            throw new RuntimeException("Asset ID is required");
        }
        
        if (requestDTO.getCategoryId() == null || requestDTO.getCategoryId().trim().isEmpty()) {
            throw new RuntimeException("Category ID is required");
        }
        
        // Create new asset
        Asset asset = new Asset(
            requestDTO.getAssetId(),
            requestDTO.getCategoryId(),
            requestDTO.getCompanyId(),
            requestDTO.getCreatedBy()
        );
        
        // Set basic fields
        asset.setSubcategoryId(requestDTO.getSubcategoryId());
        asset.setLocationId(requestDTO.getLocationId());
        asset.setStatusLabelId(requestDTO.getStatusLabelId());
        asset.setAssignedTo(requestDTO.getAssignedTo());
        asset.setAssignedToTeam(requestDTO.getAssignedToTeam());
        asset.setAssignmentDate(requestDTO.getAssignmentDate());
        
        // Set fixed data
        asset.setPurchaseDate(requestDTO.getPurchaseDate());
        asset.setPurchaseCost(requestDTO.getPurchaseCost());
        asset.setInvoiceNumber(requestDTO.getInvoiceNumber());
        asset.setWarrantyExpiry(requestDTO.getWarrantyExpiryDate());
        asset.setGstRate(requestDTO.getGstRate());
        asset.setInputTaxCreditEligible(requestDTO.getInputTaxCreditEligible());
        asset.setVendorId(requestDTO.getVendorId());
        
        // Set dynamic form data - ensure it's properly set
        if (requestDTO.getFormData() != null && !requestDTO.getFormData().isEmpty()) {
            asset.setFormData(requestDTO.getFormData());
            // Also set customFields for backward compatibility
            asset.setCustomFields(requestDTO.getFormData());
            System.out.println("Form data set: " + requestDTO.getFormData());
        } else {
            System.out.println("No form data provided in request");
        }
        
        // Handle invoice scan upload with error handling
        if (invoiceScan != null && !invoiceScan.isEmpty()) {
            try {
                String url = minioService.uploadAssetInvoice(invoiceScan, asset.getVendorId());
                asset.setInvoiceScanUrl(url);
            } catch (Exception e) {
                // Log the error but don't fail the asset creation
                System.err.println("Failed to upload invoice scan: " + e.getMessage());
                asset.setInvoiceScanUrl("upload_failed_" + System.currentTimeMillis());
            }
        } else {
            asset.setInvoiceScanUrl(null);
        }
        
        return assetRepository.save(asset);
    }
    
    /**
     * Get enhanced asset response with financial details
     */
    public Map<String, Object> getEnhancedAssetResponse(Asset asset) {
        Map<String, Object> response = new HashMap<>();
        
        // Basic asset info
        response.put("id", asset.getId());
        response.put("assetId", asset.getAssetId());
        response.put("categoryId", asset.getCategoryId());
        response.put("subcategoryId", asset.getSubcategoryId());
        response.put("companyId", asset.getCompanyId());
        response.put("locationId", asset.getLocationId());
        response.put("statusLabelId", asset.getStatusLabelId());
        response.put("assignedTo", asset.getAssignedTo());
        response.put("assignedToTeam", asset.getAssignedToTeam());
        response.put("assignmentDate", asset.getAssignmentDate());
        
        // Financial details
        Map<String, Object> financialDetails = new HashMap<>();
        financialDetails.put("purchaseDate", asset.getPurchaseDate());
        financialDetails.put("purchaseCost", asset.getPurchaseCost());
        financialDetails.put("invoiceNumber", asset.getInvoiceNumber());
        financialDetails.put("warrantyExpiry", asset.getWarrantyExpiry());
        financialDetails.put("gstRate", asset.getGstRate());
        financialDetails.put("inputTaxCreditEligible", asset.getInputTaxCreditEligible());
        financialDetails.put("vendorId", asset.getVendorId());
        financialDetails.put("invoiceScanUrl", asset.getInvoiceScanUrl());
        
        response.put("financialDetails", financialDetails);
        
        // Form data - include both formData and customFields
        response.put("formData", asset.getFormData());
        response.put("customFields", asset.getCustomFields());
        
        // Fixed data as map for backward compatibility
        Map<String, Object> fixedDataAsMap = new HashMap<>();
        fixedDataAsMap.put("gstRate", asset.getGstRate());
        fixedDataAsMap.put("purchaseDate", asset.getPurchaseDate());
        fixedDataAsMap.put("purchaseCost", asset.getPurchaseCost());
        fixedDataAsMap.put("invoiceNumber", asset.getInvoiceNumber());
        fixedDataAsMap.put("invoiceScanUrl", asset.getInvoiceScanUrl());
        fixedDataAsMap.put("warrantyExpiry", asset.getWarrantyExpiry());
        response.put("fixedDataAsMap", fixedDataAsMap);
        
        // Metadata
        response.put("createdBy", asset.getCreatedBy());
        response.put("updatedBy", asset.getUpdatedBy());
        
        return response;
    }
    
    /**
     * Get asset with enhanced response including category and form data
     */
    public AssetEnhancedResponseDTO getAssetEnhanced(String assetId) {
        Asset asset = getAssetByAssetId(assetId);
        
        // Create enhanced response
        AssetEnhancedResponseDTO response = new AssetEnhancedResponseDTO();
        response.setAssetId(asset.getAssetId());
        response.setCategoryId(asset.getCategoryId());
        response.setSubcategoryId(asset.getSubcategoryId());
        response.setCompanyId(asset.getCompanyId());
        response.setLocationId(asset.getLocationId());
        response.setStatusLabelId(asset.getStatusLabelId());
        response.setAssignedTo(asset.getAssignedTo());
        response.setAssignedToTeam(asset.getAssignedToTeam());
        response.setAssignmentDate(asset.getAssignmentDate());
        response.setCreatedBy(asset.getCreatedBy());
        response.setUpdatedBy(asset.getUpdatedBy());
        
        // Set fixed data with human-readable labels
        Map<String, Object> fixedData = new HashMap<>();
        fixedData.put("Purchase Date", asset.getPurchaseDate());
        fixedData.put("Invoice / Bill Number", asset.getInvoiceNumber());
        fixedData.put("Purchase Cost (Gross)", asset.getPurchaseCost() != null ? asset.getPurchaseCost().toString() : null);
        fixedData.put("GST Rate (%)", asset.getGstRate() != null ? asset.getGstRate().toString() : null);
        fixedData.put("Warranty Expiry Date", asset.getWarrantyExpiry());
        fixedData.put("Invoice Scan", asset.getInvoiceScanUrl());
        response.setFixedData(fixedData);
        
        // Set dynamic form data - include both formData and customFields
        if (asset.getFormData() != null && !asset.getFormData().isEmpty()) {
            response.setFormData(asset.getFormData());
        } else if (asset.getCustomFields() != null && !asset.getCustomFields().isEmpty()) {
            response.setFormData(asset.getCustomFields());
        } else {
            response.setFormData(null);
        }
        
        return response;
    }
    
    /**
     * Get all assets with enhanced response
     */
    public List<AssetEnhancedResponseDTO> getAllAssetsEnhanced() {
        List<Asset> assets = getAllAssets();
        List<AssetEnhancedResponseDTO> enhancedAssets = new ArrayList<>();
        
        for (Asset asset : assets) {
            enhancedAssets.add(getAssetEnhanced(asset.getAssetId()));
        }
        
        return enhancedAssets;
    }
    
    /**
     * Update asset with dynamic form support
     */
    public Asset updateAssetWithDynamicForm(String assetId, AssetCreateRequestDTO requestDTO, MultipartFile invoiceScan) {
        Asset existingAsset = getAssetByAssetId(assetId);
        
        // Update basic fields
        if (requestDTO.getCategoryId() != null) {
            existingAsset.setCategoryId(requestDTO.getCategoryId());
        }
        if (requestDTO.getSubcategoryId() != null) {
            existingAsset.setSubcategoryId(requestDTO.getSubcategoryId());
        }
        if (requestDTO.getLocationId() != null) {
            existingAsset.setLocationId(requestDTO.getLocationId());
        }
        if (requestDTO.getStatusLabelId() != null) {
            existingAsset.setStatusLabelId(requestDTO.getStatusLabelId());
        }
        if (requestDTO.getAssignedTo() != null) {
            existingAsset.setAssignedTo(requestDTO.getAssignedTo());
        }
        if (requestDTO.getAssignedToTeam() != null) {
            existingAsset.setAssignedToTeam(requestDTO.getAssignedToTeam());
        }
        if (requestDTO.getAssignmentDate() != null) {
            existingAsset.setAssignmentDate(requestDTO.getAssignmentDate());
        }
        
        // Update fixed data
        if (requestDTO.getPurchaseDate() != null) {
            existingAsset.setPurchaseDate(requestDTO.getPurchaseDate());
        }
        if (requestDTO.getPurchaseCost() != null) {
            existingAsset.setPurchaseCost(requestDTO.getPurchaseCost());
        }
        if (requestDTO.getInvoiceNumber() != null) {
            existingAsset.setInvoiceNumber(requestDTO.getInvoiceNumber());
        }
        if (requestDTO.getWarrantyExpiryDate() != null) {
            existingAsset.setWarrantyExpiry(requestDTO.getWarrantyExpiryDate());
        }
        if (requestDTO.getGstRate() != null) {
            existingAsset.setGstRate(requestDTO.getGstRate());
        }
        if (requestDTO.getInputTaxCreditEligible() != null) {
            existingAsset.setInputTaxCreditEligible(requestDTO.getInputTaxCreditEligible());
        }
        if (requestDTO.getVendorId() != null) {
            existingAsset.setVendorId(requestDTO.getVendorId());
        }
        
        // Update dynamic form data
        if (requestDTO.getFormData() != null) {
            existingAsset.setFormData(requestDTO.getFormData());
        }
        
        // Handle invoice scan upload
        if (invoiceScan != null && !invoiceScan.isEmpty()) {
            try {
                String url = minioService.uploadAssetInvoice(invoiceScan, existingAsset.getVendorId());
                existingAsset.setInvoiceScanUrl(url);
            } catch (Exception e) {
                // Log the error but don't fail the asset update
                System.err.println("Failed to upload invoice scan: " + e.getMessage());
                existingAsset.setInvoiceScanUrl("upload_failed_" + System.currentTimeMillis());
            }
        }
        
        existingAsset.setUpdatedBy(requestDTO.getUpdatedBy());
        
        return assetRepository.save(existingAsset);
    }
    
    /**
     * Soft delete asset (mark as inactive instead of hard delete)
     */
    public void softDeleteAsset(String assetId) {
        Asset asset = getAssetByAssetId(assetId);
        // TODO: Add a status field to Asset model for soft delete
        // For now, we'll use hard delete
        assetRepository.delete(asset);
    }
} 