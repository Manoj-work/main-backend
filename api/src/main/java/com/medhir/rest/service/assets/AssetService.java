package com.medhir.rest.service.assets;

import com.medhir.rest.model.assets.Asset;
import com.medhir.rest.dto.assets.AssetCreateRequestDTO;
import com.medhir.rest.dto.assets.AssetEnhancedResponseDTO;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.repository.assets.AssetRepository;
import com.medhir.rest.repository.assets.AssetSubCategoryRepository;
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
import java.util.regex.Pattern;

@Service
public class AssetService {
    @Autowired
    private AssetRepository assetRepository;
    @Autowired
    private AssetSubCategoryRepository assetSubCategoryRepository;
    @Autowired
    private MinioService minioService;
    @Autowired
    private AssetIdGeneratorService assetIdGeneratorService;
    @Autowired
    private AssetHistoryService assetHistoryService;
    public AssetIdGeneratorService getAssetIdGeneratorService() {
        return this.assetIdGeneratorService;
    }

    public String suggestNextAssetIdForSubcategory(String companyId, String subCategoryId) {
        var subOpt = assetSubCategoryRepository.findBySubCategoryId(subCategoryId);
        if (subOpt.isEmpty()) {
            throw new RuntimeException("Sub-category not found: " + subCategoryId);
        }
        var sub = subOpt.get();
        String prefix = sub.getPrefix() != null ? sub.getPrefix() : "";
        String prefixWithDash = prefix.isEmpty() ? "" : prefix + "-";
        String categoryId = sub.getCategoryId();

        // Find last asset within the same company and subcategory whose assetId starts with prefix-
        var lastOpt = assetRepository.findTopByCompanyIdAndSubcategoryIdAndAssetIdStartingWithOrderByAssetIdDesc(
                companyId, subCategoryId, prefixWithDash
        );

        int next = 1;
        if (lastOpt.isPresent()) {
            // Found existing asset in this subcategory - increment the suffix
            String lastId = lastOpt.get().getAssetId();
            int dash = lastId.lastIndexOf('-');
            if (dash >= 0 && dash + 1 < lastId.length()) {
                String suffix = lastId.substring(dash + 1);
                try {
                    int n = Integer.parseInt(suffix);
                    next = n + 1;
                } catch (NumberFormatException ignored) {
                    // If parsing fails, fall back to initial suffix
                    next = sub.getSuffix() != null ? sub.getSuffix() : 1;
                }
            }
        } else {
            // No existing assets in this subcategory - use initial suffix
            next = sub.getSuffix() != null ? sub.getSuffix() : 1;
        }
        return prefixWithDash + String.format("%04d", next);
    }

    public Map<String, String> suggestLastAndNextAssetId(String companyId, String categoryId, String subCategoryId) {
        var subOpt = assetSubCategoryRepository.findBySubCategoryId(subCategoryId);
        if (subOpt.isEmpty()) {
            throw new RuntimeException("Sub-category not found: " + subCategoryId);
        }
        var sub = subOpt.get();
        String prefix = sub.getPrefix() != null ? sub.getPrefix() : "";
        String prefixWithDash = prefix.isEmpty() ? "" : prefix + "-";

        // NEW LOGIC: Find the last asset created with this prefix across ALL subcategories
        System.out.println("DEBUG: Looking for assets with prefix: '" + prefixWithDash + "' in company: " + companyId);
        var lastAssetOpt = assetRepository.findTopByCompanyIdAndAssetIdStartingWithOrderByAssetIdDesc(
                companyId, prefixWithDash
        );

        String lastAssetId = null;
        int nextSuffix = 1;
        
        if (lastAssetOpt.isPresent()) {
            // Found existing asset with this prefix - extract suffix and increment
            String lastAsset = lastAssetOpt.get().getAssetId();
            System.out.println("DEBUG: Found last asset with prefix: " + lastAsset);
            int dash = lastAsset.lastIndexOf('-');
            if (dash >= 0 && dash + 1 < lastAsset.length()) {
                String suffix = lastAsset.substring(dash + 1);
                try {
                    int currentSuffix = Integer.parseInt(suffix);
                    nextSuffix = currentSuffix + 1;
                    lastAssetId = lastAsset;
                    System.out.println("DEBUG: Extracted suffix: " + suffix + ", next suffix: " + nextSuffix);
                } catch (NumberFormatException ignored) {
                    // If parsing fails, fall back to subcategory's suffix
                    System.out.println("DEBUG: Failed to parse suffix, using subcategory suffix");
                    lastAssetId = null;
                    nextSuffix = sub.getSuffix() != null ? sub.getSuffix() : 1;
                }
            }
        } else {
            // No existing assets with this prefix - use subcategory's suffix as starting point
            System.out.println("DEBUG: No assets found with prefix, using subcategory suffix: " + (sub.getSuffix() != null ? sub.getSuffix() : 1));
            lastAssetId = null; // No actual asset exists yet
            nextSuffix = sub.getSuffix() != null ? sub.getSuffix() : 1;
        }

        String nextAssetId = prefixWithDash + String.format("%04d", nextSuffix);
        System.out.println("DEBUG: Final result - lastAssetId: " + lastAssetId + ", nextAssetId: " + nextAssetId + ", prefix: " + prefix);
        
        Map<String, String> result = new HashMap<>();
        result.put("lastAssetId", lastAssetId);
        result.put("nextAssetId", nextAssetId);
        result.put("prefix", prefix);
        return result;
    }
    // @Autowired other services for validation (category, location, etc.)

    private static final Pattern ASSET_ID_PATTERN = Pattern.compile("^[A-Z]{2,}-[A-Z]{2,}-\\d{4}$");

    /**
     * Get all assets for a specific company (company-isolated)
     * @param companyId Company ID to filter assets
     * @return List of assets for the specified company
     */
    public List<Asset> getAllAssetsByCompany(String companyId) {
        System.out.println("DEBUG: AssetService.getAllAssetsByCompany called with companyId: " + companyId);
        
        List<Asset> assets = assetRepository.findByCompanyId(companyId);
        System.out.println("DEBUG: Repository returned " + assets.size() + " assets for company: " + companyId);
        
        // Log each asset for debugging
        for (Asset asset : assets) {
            System.out.println("DEBUG: Found asset: " + asset.getAssetId() + " with companyId: " + asset.getCompanyId());
        }
        
        return assets;
    }
    
    public List<Asset> getAssetsByCompany(String companyId) {
        return assetRepository.findByCompanyId(companyId);
    }

    public Asset getAssetById(String id) {
        Optional<Asset> asset = assetRepository.findById(id);
        if (asset.isPresent()) {
            return asset.get();
        }
        throw new ResourceNotFoundException("Asset not found with id: " + id);
    }

    public Asset getAssetByAssetId(String companyId, String assetId) {
        System.out.println("DEBUG: AssetService.getAssetByAssetId called with companyId: " + companyId + ", assetId: " + assetId);
        Optional<Asset> asset = assetRepository.findByCompanyIdAndAssetId(companyId, assetId);
        System.out.println("DEBUG: Repository returned: " + (asset.isPresent() ? "Asset found" : "Asset not found"));
        if (asset.isPresent()) {
            return asset.get();
        }
        throw new ResourceNotFoundException("Asset not found with assetId: " + assetId);
    }

    public Asset patchAssetByAssetId(String companyId, String assetId, Asset updatedAsset, MultipartFile invoiceScan) {
        Asset existingAsset = getAssetByAssetId(companyId, assetId);
        return patchAssetInternal(existingAsset, updatedAsset, invoiceScan);
    }

    private Asset patchAssetInternal(Asset existingAsset, Asset updatedAsset, MultipartFile invoiceScan) {
        // Update only non-null fields (partial update)
        String actor = updatedAsset.getUpdatedBy();
        String companyId = existingAsset.getCompanyId();
        String assetBusinessId = existingAsset.getAssetId();
        if (updatedAsset.getCategoryId() != null) {
            existingAsset.setCategoryId(updatedAsset.getCategoryId());
        }
        if (updatedAsset.getSubcategoryId() != null) {
            existingAsset.setSubcategoryId(updatedAsset.getSubcategoryId());
        }
        java.util.Map<String, String> oldVals = new java.util.HashMap<>();
        java.util.Map<String, String> newVals = new java.util.HashMap<>();
        if (updatedAsset.getLocationId() != null) {
            oldVals.put("locationId", existingAsset.getLocationId());
            newVals.put("locationId", updatedAsset.getLocationId());
            existingAsset.setLocationId(updatedAsset.getLocationId());
        }
        if (updatedAsset.getStatusLabelId() != null) {
            oldVals.put("statusLabelId", existingAsset.getStatusLabelId());
            newVals.put("statusLabelId", updatedAsset.getStatusLabelId());
            existingAsset.setStatusLabelId(updatedAsset.getStatusLabelId());
        }

        if (updatedAsset.getPurchaseDate() != null) {
            existingAsset.setPurchaseDate(updatedAsset.getPurchaseDate());
        }
        if (updatedAsset.getPurchaseCost() != null) {
            existingAsset.setPurchaseCost(updatedAsset.getPurchaseCost());
        }

        if (updatedAsset.getInvoiceNumber() != null) {
            existingAsset.setInvoiceNumber(updatedAsset.getInvoiceNumber());
        }
        if (updatedAsset.getWarrantyExpiry() != null) {
            existingAsset.setWarrantyExpiry(updatedAsset.getWarrantyExpiry());
        }
        if (updatedAsset.getCustomFields() != null) {
            assetHistoryService.recordChange(companyId, assetBusinessId, "customFields", null, "UPDATED", actor);
            existingAsset.setCustomFields(updatedAsset.getCustomFields());
        }
        // Persist dynamic form data when provided (supports alias via @JsonAlias)
        if (updatedAsset.getFormData() != null) {
            assetHistoryService.recordChange(companyId, assetBusinessId, "formData", null, "UPDATED", actor);
            existingAsset.setFormData(updatedAsset.getFormData());
        }
        if (updatedAsset.getGstRate() != null) {
            existingAsset.setGstRate(updatedAsset.getGstRate());
        }

        
        // Handle invoice scan upload
        if (invoiceScan != null && !invoiceScan.isEmpty()) {
            try {
                // Note: vendorId field removed, using companyId as fallback for file organization
                String url = minioService.uploadAssetInvoice(invoiceScan, existingAsset.getCompanyId());
                existingAsset.setInvoiceScanUrl(url);
            } catch (Exception e) {
                // Log the error but don't fail the asset update
                System.err.println("Failed to upload invoice scan: " + e.getMessage());
                existingAsset.setInvoiceScanUrl("upload_failed_" + System.currentTimeMillis());
            }
        }


        if (updatedAsset.getAssignedDepartmentId() != null) {
            oldVals.put("assignedDepartmentId", existingAsset.getAssignedDepartmentId());
            newVals.put("assignedDepartmentId", updatedAsset.getAssignedDepartmentId());
            existingAsset.setAssignedDepartmentId(updatedAsset.getAssignedDepartmentId());
        }
        if (updatedAsset.getAssignedEmployeeId() != null) {
            oldVals.put("assignedEmployeeId", existingAsset.getAssignedEmployeeId());
            newVals.put("assignedEmployeeId", updatedAsset.getAssignedEmployeeId());
            existingAsset.setAssignedEmployeeId(updatedAsset.getAssignedEmployeeId());
        }
        if (updatedAsset.getAssignedDepartment() != null) {
            oldVals.put("assignedDepartment", existingAsset.getAssignedDepartment());
            newVals.put("assignedDepartment", updatedAsset.getAssignedDepartment());
            existingAsset.setAssignedDepartment(updatedAsset.getAssignedDepartment());
        }
        if (updatedAsset.getAssignedTo() != null) {
            oldVals.put("assignedTo", existingAsset.getAssignedTo());
            newVals.put("assignedTo", updatedAsset.getAssignedTo());
            existingAsset.setAssignedTo(updatedAsset.getAssignedTo());
        }
        if (updatedAsset.getAssignmentDate() != null) {
            assetHistoryService.recordChange(companyId, assetBusinessId, "assignmentDate", existingAsset.getAssignmentDate(), updatedAsset.getAssignmentDate(), actor);
            existingAsset.setAssignmentDate(updatedAsset.getAssignmentDate());
        }

        // Emit one combined event with all tracked diffs
        assetHistoryService.recordCombinedUpdate(companyId, assetBusinessId, actor, oldVals, newVals);
        return assetRepository.save(existingAsset);
    }

    public Asset createAsset(Asset asset) {
        // Normalize warranty field if DTO-style naming was used upstream
        if (asset.getWarrantyExpiry() == null && asset.getWarrantyExpiry() == null) {
            // no-op: Asset model has only warrantyExpiry; DTO handles aliasing
        }
        
        // Respect incoming assetId when provided and unique per company; otherwise generate
        String companyId = asset.getCompanyId();
        String requestedId = asset.getAssetId();
        if (requestedId != null && !requestedId.trim().isEmpty()) {
            String trimmed = requestedId.trim();
            if (companyId != null && assetRepository.existsByCompanyIdAndAssetId(companyId, trimmed)) {
                throw new RuntimeException("Asset ID already exists for this company: " + trimmed);
            }
            // Always honor FE-provided assetId (including its 4-digit number)
            asset.setAssetId(trimmed);
            // If subcategory present, store assetId under the subcategory
            // Note: AssetSubCategory model only supports name, prefix, and suffix fields
            // if (asset.getSubcategoryId() != null) {
            //     var subOpt = assetSubCategoryRepository.findBySubCategoryId(asset.getSubcategoryId());
            //     subOpt.ifPresent(sub -> {
            //         // sub.setAssetId(trimmed); // Field not available in simplified model
            //         assetSubCategoryRepository.save(sub);
            //     });
            // }
        } else {
            // FE must supply assetId; backend will not auto-generate
            throw new RuntimeException("Asset ID is required in request");
        }
        
        // No file upload on create; if FE pre-uploaded and provided URL, keep it as-is
        Asset saved = assetRepository.save(asset);
        try {
            assetHistoryService.recordCreation(saved, saved.getCreatedBy());
        } catch (Exception ignored) {}
        return saved;
    }

    public Asset patchAsset(String id, Asset updatedAsset, MultipartFile invoiceScan) {
        Asset existingAsset = getAssetById(id);
        return patchAssetInternal(existingAsset, updatedAsset, invoiceScan);
    }

    public Asset updateAsset(String id, Asset updatedAsset, MultipartFile invoiceScan) {
        Asset existingAsset = getAssetById(id);
        String actor = updatedAsset.getUpdatedBy();
        String companyId = existingAsset.getCompanyId();
        String assetBusinessId = existingAsset.getAssetId();
        
        // Update all fields
        existingAsset.setCategoryId(updatedAsset.getCategoryId());
        existingAsset.setSubcategoryId(updatedAsset.getSubcategoryId());
        // Category/subcategory changes are structural; record them as updated
        assetHistoryService.recordChange(companyId, assetBusinessId, "categoryId", null, updatedAsset.getCategoryId(), actor);
        assetHistoryService.recordChange(companyId, assetBusinessId, "subcategoryId", null, updatedAsset.getSubcategoryId(), actor);
        assetHistoryService.recordChange(companyId, assetBusinessId, "locationId", existingAsset.getLocationId(), updatedAsset.getLocationId(), actor);
        existingAsset.setLocationId(updatedAsset.getLocationId());
        assetHistoryService.recordChange(companyId, assetBusinessId, "statusLabelId", existingAsset.getStatusLabelId(), updatedAsset.getStatusLabelId(), actor);
        existingAsset.setStatusLabelId(updatedAsset.getStatusLabelId());
        existingAsset.setPurchaseDate(updatedAsset.getPurchaseDate());
        existingAsset.setPurchaseCost(updatedAsset.getPurchaseCost());
        existingAsset.setInvoiceNumber(updatedAsset.getInvoiceNumber());
        existingAsset.setWarrantyExpiry(updatedAsset.getWarrantyExpiry());
        assetHistoryService.recordChange(companyId, assetBusinessId, "formData", null, "UPDATED", actor);
        existingAsset.setFormData(updatedAsset.getFormData());
        assetHistoryService.recordChange(companyId, assetBusinessId, "customFields", null, "UPDATED", actor);
        existingAsset.setCustomFields(updatedAsset.getCustomFields());
        existingAsset.setGstRate(updatedAsset.getGstRate());

        existingAsset.setAssignmentDate(updatedAsset.getAssignmentDate());
        
        // Handle assignment fields
        if (updatedAsset.getAssignedDepartment() != null) {
            existingAsset.setAssignedDepartment(updatedAsset.getAssignedDepartment());
        }
        if (updatedAsset.getAssignedDepartmentId() != null) {
            existingAsset.setAssignedDepartmentId(updatedAsset.getAssignedDepartmentId());
        }
        if (updatedAsset.getAssignedEmployeeId() != null) {
            existingAsset.setAssignedEmployeeId(updatedAsset.getAssignedEmployeeId());
        }
        if (updatedAsset.getAssignedTo() != null) {
            existingAsset.setAssignedTo(updatedAsset.getAssignedTo());
        }
        
        // Handle invoice scan upload
        if (invoiceScan != null && !invoiceScan.isEmpty()) {
            try {
                // Note: vendorId field removed, using companyId as fallback for file organization
                String url = minioService.uploadAssetInvoice(invoiceScan, existingAsset.getCompanyId());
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
    
    public Map<String, Object> getAssetWithCustomForms(String companyId, String assetId) {
        Asset asset = getAssetByAssetId(companyId, assetId);
        Map<String, Object> result = new HashMap<>();
        result.put("asset", asset);
        
        // TODO: Integrate with CustomFormService to get form data
        // This would require injecting CustomFormService
        // List<CustomFormData> formData = customFormService.getAllFormDataForAsset(assetId);
        // result.put("customFormData", formData);
        
        return result;
    }
    
    public Asset updateAssetCustomFields(String companyId, String assetId, Map<String, Object> customFields) {
        Asset asset = getAssetByAssetId(companyId, assetId);
        asset.setCustomFields(customFields);
        return assetRepository.save(asset);
    }
    
    public Map<String, Object> validateAsset(String companyId, String assetId) {
        Asset asset = getAssetByAssetId(companyId, assetId);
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
    public Asset createAssetWithDynamicForm(AssetCreateRequestDTO requestDTO) {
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

        asset.setAssignedDepartment(requestDTO.getAssignedDepartment());
        asset.setAssignedDepartmentId(requestDTO.getAssignedDepartmentId());
        asset.setAssignedEmployeeId(requestDTO.getAssignedEmployeeId());
        asset.setAssignedTo(requestDTO.getAssignedTo());
        asset.setAssignmentDate(requestDTO.getAssignmentDate());
        
        // Set fixed data
        asset.setPurchaseDate(requestDTO.getPurchaseDate());
        asset.setPurchaseCost(requestDTO.getPurchaseCost());
        asset.setInvoiceNumber(requestDTO.getInvoiceNumber());
        asset.setWarrantyExpiry(requestDTO.getWarrantyExpiryDate());
        asset.setGstRate(requestDTO.getGstRate());

        
        // Set dynamic form data - ensure it's properly set
        if (requestDTO.getFormData() != null && !requestDTO.getFormData().isEmpty()) {
            asset.setFormData(requestDTO.getFormData());
            // Also set customFields for backward compatibility
            asset.setCustomFields(requestDTO.getFormData());
            System.out.println("Form data set: " + requestDTO.getFormData());
        } else {
            System.out.println("No form data provided in request");
        }
        
        // No file upload on create; if FE pre-uploaded and provided URL, keep it as-is
        
        // Save the asset first
        Asset savedAsset = assetRepository.save(asset);
        
        // Update subcategory's assetId for future asset ID generation
        // Note: AssetSubCategory model only supports name, prefix, and suffix fields
        // if (savedAsset.getSubcategoryId() != null) {
        //     var subOpt = assetSubCategoryRepository.findBySubCategoryId(savedAsset.getSubcategoryId());
        //     subOpt.ifPresent(sub -> {
        //         // sub.setAssetId(savedAsset.getAssetId()); // Field not available in simplified model
        //         assetSubCategoryRepository.save(sub);
        //     });
        // }
        
        return savedAsset;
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
        response.put("assignedDepartment", asset.getAssignedDepartment());
        response.put("assignmentDate", asset.getAssignmentDate());
        
        // Financial details
        Map<String, Object> financialDetails = new HashMap<>();
        financialDetails.put("purchaseDate", asset.getPurchaseDate());
        financialDetails.put("purchaseCost", asset.getPurchaseCost());
        financialDetails.put("invoiceNumber", asset.getInvoiceNumber());
        financialDetails.put("warrantyExpiry", asset.getWarrantyExpiry());
        financialDetails.put("gstRate", asset.getGstRate());

        financialDetails.put("invoiceScanUrl", asset.getInvoiceScanUrl());
        
        response.put("financialDetails", financialDetails);
        
        // Form data - include both formData and customFields
        response.put("formData", asset.getFormData());
        response.put("customFields", asset.getCustomFields());
        
        // Note: Removed fixedDataAsMap to avoid duplicating financial details in response
        
        // Metadata
        response.put("createdBy", asset.getCreatedBy());
        response.put("updatedBy", asset.getUpdatedBy());
        
        return response;
    }
    
    /**
     * Get asset with enhanced response including category and form data
     */
    public AssetEnhancedResponseDTO getAssetEnhanced(String companyId, String assetId) {
        Asset asset = getAssetByAssetId(companyId, assetId);
        
        // Create enhanced response
        AssetEnhancedResponseDTO response = new AssetEnhancedResponseDTO();
        response.setAssetId(asset.getAssetId());
        response.setCategoryId(asset.getCategoryId());
        response.setSubcategoryId(asset.getSubcategoryId());
        response.setCompanyId(asset.getCompanyId());
        response.setLocationId(asset.getLocationId());
        response.setStatusLabelId(asset.getStatusLabelId());
        response.setAssignedDepartment(asset.getAssignedDepartment());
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
     * Get all assets with enhanced response for a specific company
     * @param companyId Company ID to filter assets
     * @return List of enhanced asset responses for the company
     */
    public List<AssetEnhancedResponseDTO> getAllAssetsEnhancedByCompany(String companyId) {
        List<Asset> assets = getAssetsByCompany(companyId);
        List<AssetEnhancedResponseDTO> enhancedAssets = new ArrayList<>();
        
        for (Asset asset : assets) {
            enhancedAssets.add(getAssetEnhanced(asset.getCompanyId(), asset.getAssetId()));
        }
        
        return enhancedAssets;
    }
    
    /**
     * Update asset with dynamic form support
     */
    public Asset updateAssetWithDynamicForm(String companyId, String assetId, AssetCreateRequestDTO requestDTO, MultipartFile invoiceScan) {
        Asset existingAsset = getAssetByAssetId(companyId, assetId);
        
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
        if (requestDTO.getAssignedDepartment() != null) {
            existingAsset.setAssignedDepartment(requestDTO.getAssignedDepartment());
        }
        if (requestDTO.getAssignedDepartmentId() != null) {
            existingAsset.setAssignedDepartmentId(requestDTO.getAssignedDepartmentId());
        }
        if (requestDTO.getAssignedEmployeeId() != null) {
            existingAsset.setAssignedEmployeeId(requestDTO.getAssignedEmployeeId());
        }
        if (requestDTO.getAssignedTo() != null) {
            existingAsset.setAssignedTo(requestDTO.getAssignedTo());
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


        
        // Update dynamic form data
        if (requestDTO.getFormData() != null) {
            existingAsset.setFormData(requestDTO.getFormData());
        }
        
        // Handle invoice scan upload
        if (invoiceScan != null && !invoiceScan.isEmpty()) {
            try {
                // Note: vendorId field removed, using companyId as fallback for file organization
                String url = minioService.uploadAssetInvoice(invoiceScan, existingAsset.getCompanyId());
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
    public void softDeleteAsset(String companyId, String assetId) {
        Asset asset = getAssetByAssetId(companyId, assetId);
        // TODO: Add a status field to Asset model for soft delete
        // For now, we'll use hard delete
        assetRepository.delete(asset);
    }

    /**
     * Get assets by category ID for a specific company
     * @param companyId Company ID to filter assets
     * @param categoryId Category ID
     * @return List of assets in the specified category for the company
     */
    public List<Asset> getAssetsByCategoryForCompany(String companyId, String categoryId) {
        List<Asset> assets = assetRepository.findByCategoryId(categoryId);
        // Filter by company for additional security
        return assets.stream()
            .filter(asset -> companyId.equals(asset.getCompanyId()))
            .collect(java.util.stream.Collectors.toList());
    }

    /**
     * Get assets by company with enhanced response
     * @param companyId Company ID to filter assets
     * @return List of enhanced asset responses for the company
     */
    public List<AssetEnhancedResponseDTO> getAssetsByCompanyEnhanced(String companyId) {
        List<Asset> assets = getAssetsByCompany(companyId);
        List<AssetEnhancedResponseDTO> enhancedAssets = new ArrayList<>();
        
        for (Asset asset : assets) {
            enhancedAssets.add(getAssetEnhanced(asset.getCompanyId(), asset.getAssetId()));
        }
        
        return enhancedAssets;
    }
} 