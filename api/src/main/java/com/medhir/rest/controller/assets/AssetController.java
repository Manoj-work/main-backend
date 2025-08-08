package com.medhir.rest.controller.assets;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medhir.rest.model.assets.Asset;
import com.medhir.rest.dto.assets.AssetDTO;
import com.medhir.rest.dto.assets.AssetResponseDTO;
import com.medhir.rest.dto.assets.AssetCreateRequestDTO;
import com.medhir.rest.dto.assets.AssetEnhancedResponseDTO;
import com.medhir.rest.service.assets.AssetService;
import com.medhir.rest.service.assets.AssetSettingService;
import com.medhir.rest.mapper.assets.AssetMapper;
import com.medhir.rest.utils.MinioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/assets")
public class AssetController {
    @Autowired
    private AssetService assetService;
    
    @Autowired
    private AssetSettingService assetSettingService;
    
    @Autowired
    private AssetMapper assetMapper;

    @Autowired
    private MinioService minioService;

    /**
     * Get all assets
     * @return List of all assets
     */
    @GetMapping
    public ResponseEntity<List<Asset>> getAllAssets() {
        List<Asset> assets = assetService.getAllAssets();
        return ResponseEntity.ok(assets);
    }
    
    /**
     * Get all assets with detailed information (categories, locations, status labels)
     * @return List of assets with detailed information
     */
    @GetMapping("/detailed")
    public ResponseEntity<List<AssetResponseDTO>> getAllAssetsDetailed() {
        List<Asset> assets = assetService.getAllAssets();
        List<AssetResponseDTO> detailedAssets = assetMapper.toResponseDTOList(assets, null, null, null);
        return ResponseEntity.ok(detailedAssets);
    }

    /**
     * Get asset by MongoDB ID
     * @param id MongoDB Asset ID
     * @return Asset details
     */
    @GetMapping("/{id}")
    public ResponseEntity<Asset> getAssetById(@PathVariable String id) {
        Asset asset = assetService.getAssetById(id);
        return ResponseEntity.ok(asset);
    }

    /**
     * Get asset by Asset ID (auto-generated ID like D-03-3001)
     * @param assetId Asset ID (e.g., D-03-3001)
     * @return Asset details
     */
    @GetMapping("/asset/{assetId}")
    public ResponseEntity<Asset> getAssetByAssetId(@PathVariable String assetId) {
        Asset asset = assetService.getAssetByAssetId(assetId);
        return ResponseEntity.ok(asset);
    }
    
    /**
     * Get asset by Asset ID with detailed information
     * @param assetId Asset ID (e.g., D-03-3001)
     * @return Asset details with category, location, and status information
     */
    @GetMapping("/asset/{assetId}/detailed")
    public ResponseEntity<AssetResponseDTO> getAssetByAssetIdDetailed(@PathVariable String assetId) {
        Asset asset = assetService.getAssetByAssetId(assetId);
        AssetResponseDTO detailedAsset = assetMapper.toResponseDTO(asset, null, null, null, null, null);
        return ResponseEntity.ok(detailedAsset);
    }

    /**
     * Partially update asset by Asset ID (PATCH) - JSON only
     * @param assetId Asset ID (e.g., D-03-3001)
     * @param asset Updated asset data (only fields to update)
     * @return ResponseEntity with success message
     */
    @PatchMapping(value = "/asset/{assetId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> patchAssetByAssetId(
            @PathVariable String assetId,
            @RequestBody Asset asset) {
        Asset updated = assetService.patchAssetByAssetId(assetId, asset, null);
        return ResponseEntity.ok(Map.of(
                "message", "Asset updated successfully",
                "assetId", updated.getAssetId(),
                "asset", updated
        ));
    }

    /**
     * Create a new asset with optional invoice scan upload.
     * @param assetJson JSON string representing the asset
     * @param invoiceScan Multipart file for invoice scan
     * @return ResponseEntity with message and assetId
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> createAsset(
            @RequestPart("asset") String assetJson,
            @RequestPart(value = "invoiceScan", required = false) MultipartFile invoiceScan) throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        Asset asset = mapper.readValue(assetJson, Asset.class);
        Asset saved = assetService.createAsset(asset, invoiceScan);
        return ResponseEntity.ok(Map.of(
                "message", "Asset created successfully",
                "assetId", saved.getAssetId()
        ));
    }
    
    /**
     * Create a new asset with DTO validation and category integration.
     * @param assetDTO Asset DTO with validation
     * @param invoiceScan Multipart file for invoice scan
     * @return ResponseEntity with message and assetId
     */
    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> createAssetWithDTO(
            @RequestPart("asset") AssetDTO assetDTO,
            @RequestPart(value = "invoiceScan", required = false) MultipartFile invoiceScan) {
        try {
            // Validate category exists
            if (assetDTO.getCategoryId() != null) {
                assetSettingService.getCategoryByCategoryId(assetDTO.getCategoryId());
            }
            
            Asset asset = assetMapper.toModel(assetDTO);
            Asset saved = assetService.createAsset(asset, invoiceScan);
            
            return ResponseEntity.ok(Map.of(
                    "message", "Asset created successfully",
                    "assetId", saved.getAssetId(),
                    "asset", assetMapper.toResponseDTO(saved, null, null, null, null, null)
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Partially update an existing asset (PATCH) - JSON only
     * @param id Asset ID
     * @param asset Updated asset data (only fields to update)
     * @return ResponseEntity with success message
     */
    @PatchMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> patchAssetJson(
            @PathVariable String id,
            @RequestBody Asset asset) {
        Asset updated = assetService.patchAsset(id, asset, null);
        return ResponseEntity.ok(Map.of(
                "message", "Asset updated successfully",
                "assetId", updated.getAssetId(),
                "asset", updated
        ));
    }

    /**
     * Partially update an existing asset (PATCH) - With file upload
     * @param id Asset ID
     * @param assetJson Updated asset data (only fields to update)
     * @param invoiceScan Optional new invoice scan
     * @return ResponseEntity with success message
     */
    @PatchMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> patchAssetWithFile(
            @PathVariable String id,
            @RequestPart("asset") String assetJson,
            @RequestPart(value = "invoiceScan", required = false) MultipartFile invoiceScan) throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        Asset asset = mapper.readValue(assetJson, Asset.class);
        Asset updated = assetService.patchAsset(id, asset, invoiceScan);
        return ResponseEntity.ok(Map.of(
                "message", "Asset updated successfully",
                "assetId", updated.getAssetId(),
                "asset", updated
        ));
    }

    /**
     * Completely replace an existing asset (PUT)
     * @param id Asset ID
     * @param assetJson Complete asset data
     * @param invoiceScan Optional new invoice scan
     * @return ResponseEntity with success message
     */
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> updateAsset(
            @PathVariable String id,
            @RequestPart("asset") String assetJson,
            @RequestPart(value = "invoiceScan", required = false) MultipartFile invoiceScan) throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        Asset asset = mapper.readValue(assetJson, Asset.class);
        Asset updated = assetService.updateAsset(id, asset, invoiceScan);
        return ResponseEntity.ok(Map.of(
                "message", "Asset replaced successfully",
                "assetId", updated.getAssetId(),
                "asset", updated
        ));
    }

    /**
     * Delete an asset
     * @param id Asset ID
     * @return ResponseEntity with success message
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAsset(@PathVariable String id) {
        assetService.deleteAsset(id);
        return ResponseEntity.ok(Map.of("message", "Asset deleted successfully"));
    }
    
    // Enhanced endpoints for dynamic form support
    
    /**
     * Create asset with dynamic form support
     * @param requestDTO Asset creation request with dynamic form data
     * @param invoiceScan Optional invoice scan file
     * @return ResponseEntity with created asset details
     */
    @PostMapping(value = "/create-enhanced", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> createAssetEnhanced(
            @RequestPart("asset") AssetCreateRequestDTO requestDTO,
            @RequestPart(value = "invoiceScan", required = false) MultipartFile invoiceScan) {
        try {
            Asset createdAsset = assetService.createAssetWithDynamicForm(requestDTO, invoiceScan);
            
            // Get enhanced response with financial details
            Map<String, Object> enhancedResponse = assetService.getEnhancedAssetResponse(createdAsset);
            
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Asset created successfully",
                    "assetId", createdAsset.getAssetId(),
                    "asset", enhancedResponse
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", e.getMessage()
            ));
        }
    }
    
    /**
     * Get asset with enhanced response including category and form data
     * @param assetId Asset ID
     * @return Enhanced asset response with fixed and dynamic form data
     */
    @GetMapping("/{assetId}/enhanced")
    public ResponseEntity<AssetEnhancedResponseDTO> getAssetEnhanced(@PathVariable String assetId) {
        try {
            AssetEnhancedResponseDTO enhancedAsset = assetService.getAssetEnhanced(assetId);
            return ResponseEntity.ok(enhancedAsset);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    /**
     * Get all assets with enhanced response
     * @return List of enhanced asset responses
     */
    @GetMapping("/enhanced")
    public ResponseEntity<List<AssetEnhancedResponseDTO>> getAllAssetsEnhanced() {
        List<AssetEnhancedResponseDTO> enhancedAssets = assetService.getAllAssetsEnhanced();
        return ResponseEntity.ok(enhancedAssets);
    }
    
    /**
     * Update asset with dynamic form support
     * @param assetId Asset ID
     * @param requestDTO Asset update request with dynamic form data
     * @param invoiceScan Optional new invoice scan file
     * @return ResponseEntity with updated asset details
     */
    @PutMapping(value = "/{assetId}/enhanced", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> updateAssetEnhanced(
            @PathVariable String assetId,
            @RequestPart("asset") AssetCreateRequestDTO requestDTO,
            @RequestPart(value = "invoiceScan", required = false) MultipartFile invoiceScan) {
        try {
            Asset updatedAsset = assetService.updateAssetWithDynamicForm(assetId, requestDTO, invoiceScan);
            
            // Get enhanced response with financial details
            Map<String, Object> enhancedResponse = assetService.getEnhancedAssetResponse(updatedAsset);
            
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Asset updated successfully",
                    "assetId", updatedAsset.getAssetId(),
                    "asset", enhancedResponse
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", e.getMessage()
            ));
        }
    }
    
    /**
     * Soft delete asset
     * @param assetId Asset ID
     * @return ResponseEntity with success message
     */
    @DeleteMapping("/{assetId}/soft")
    public ResponseEntity<Map<String, String>> softDeleteAsset(@PathVariable String assetId) {
        try {
            assetService.softDeleteAsset(assetId);
            return ResponseEntity.ok(Map.of("message", "Asset deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get assets by category with enhanced response
     * @param categoryId Category ID
     * @return List of enhanced asset responses for the category
     */
    @GetMapping("/category/{categoryId}/enhanced")
    public ResponseEntity<List<AssetEnhancedResponseDTO>> getAssetsByCategoryEnhanced(@PathVariable String categoryId) {
        try {
            List<Asset> assets = assetService.getAssetsByCategory(categoryId);
            List<AssetEnhancedResponseDTO> enhancedAssets = new java.util.ArrayList<>();
            
            for (Asset asset : assets) {
                enhancedAssets.add(assetService.getAssetEnhanced(asset.getAssetId()));
            }
            
            return ResponseEntity.ok(enhancedAssets);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }
    
    /**
     * Get assets by company with enhanced response
     * @param companyId Company ID
     * @return List of enhanced asset responses for the company
     */
    @GetMapping("/company/{companyId}/enhanced")
    public ResponseEntity<List<AssetEnhancedResponseDTO>> getAssetsByCompanyEnhanced(@PathVariable String companyId) {
        try {
            // TODO: Add method to AssetService to get assets by company
            // For now, we'll get all assets and filter by company
            List<AssetEnhancedResponseDTO> allAssets = assetService.getAllAssetsEnhanced();
            List<AssetEnhancedResponseDTO> companyAssets = allAssets.stream()
                    .filter(asset -> companyId.equals(asset.getCompanyId()))
                    .collect(java.util.stream.Collectors.toList());
            
            return ResponseEntity.ok(companyAssets);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    //   Get asset invoice file URL
    @GetMapping("/{id}/invoice-url")
    public ResponseEntity<Map<String, String>> getAssetInvoiceUrl(@PathVariable String id) {
        Asset asset = assetService.getAssetById(id);
        if (asset.getInvoiceScanUrl() != null && !asset.getInvoiceScanUrl().isEmpty()) {
            return ResponseEntity.ok(Map.of("invoiceUrl", asset.getInvoiceScanUrl()));
        } else {
            return ResponseEntity.ok(Map.of("invoiceUrl", null));
        }
    }

    //  Download asset invoice file
    @GetMapping("/{id}/invoice-download")
    public ResponseEntity<?> downloadAssetInvoice(@PathVariable String id) {
        Asset asset = assetService.getAssetById(id);
        if (asset.getInvoiceScanUrl() != null && !asset.getInvoiceScanUrl().isEmpty()) {
            // TODO: Implement proper download functionality using streamImageFromMinio or create downloadFile method
            return ResponseEntity.status(501).body("Download functionality not implemented");
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // New endpoints for category and custom form integration
    
    /**
     * Get assets by category ID
     * @param categoryId Category ID
     * @return List of assets in the specified category
     */
    @GetMapping("/category/{categoryId}")
    public ResponseEntity<List<Asset>> getAssetsByCategory(@PathVariable String categoryId) {
        List<Asset> assets = assetService.getAssetsByCategory(categoryId);
        return ResponseEntity.ok(assets);
    }
    
    /**
     * Get assets with custom form data
     * @param assetId Asset ID
     * @return Asset with custom form data
     */
    @GetMapping("/{assetId}/with-custom-forms")
    public ResponseEntity<Map<String, Object>> getAssetWithCustomForms(@PathVariable String assetId) {
        Map<String, Object> assetWithForms = assetService.getAssetWithCustomForms(assetId);
        return ResponseEntity.ok(assetWithForms);
    }
    
    /**
     * Update asset custom fields
     * @param assetId Asset ID
     * @param customFields Custom fields data
     * @return Updated asset
     */
    @PatchMapping("/{assetId}/custom-fields")
    public ResponseEntity<Map<String, Object>> updateAssetCustomFields(
            @PathVariable String assetId,
            @RequestBody Map<String, Object> customFields) {
        Asset updated = assetService.updateAssetCustomFields(assetId, customFields);
        return ResponseEntity.ok(Map.of(
                "message", "Asset custom fields updated successfully",
                "assetId", updated.getAssetId(),
                "asset", updated
        ));
    }
    
    /**
     * Validate asset against category requirements
     * @param assetId Asset ID
     * @return Validation result
     */
    @GetMapping("/{assetId}/validate")
    public ResponseEntity<Map<String, Object>> validateAsset(@PathVariable String assetId) {
        Map<String, Object> validationResult = assetService.validateAsset(assetId);
        return ResponseEntity.ok(validationResult);
    }
} 