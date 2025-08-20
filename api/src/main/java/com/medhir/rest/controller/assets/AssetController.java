package com.medhir.rest.controller.assets;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medhir.rest.model.assets.Asset;
import com.medhir.rest.dto.assets.AssetDTO;
import com.medhir.rest.dto.assets.AssetResponseDTO;
import com.medhir.rest.dto.assets.AssetCreateRequestDTO;
import com.medhir.rest.dto.assets.AssetEnhancedResponseDTO;
import com.medhir.rest.dto.assets.AssetSubCategoryGetDTO;
import com.medhir.rest.service.assets.AssetService;
import com.medhir.rest.service.assets.AssetHistoryService;
import com.medhir.rest.service.assets.AssetSettingService;
import com.medhir.rest.mapper.assets.AssetMapper;
import com.medhir.rest.utils.MinioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.HttpStatus;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;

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

    @Autowired
    private AssetHistoryService assetHistoryService;

    /**
     * Get all assets for the authenticated user's company
     * @return List of assets for the user's company only
     */
    @GetMapping
    public ResponseEntity<List<Asset>> getAllAssets() {
        System.out.println("DEBUG: getAllAssets endpoint called");
        String companyId = extractCompanyIdFromJWT();
        System.out.println("DEBUG: Extracted companyId from JWT: " + companyId);
        
        List<Asset> assets = assetService.getAllAssetsByCompany(companyId);
        System.out.println("DEBUG: Service returned " + assets.size() + " assets");
        
        // Log each asset's company ID for debugging
        for (Asset asset : assets) {
            System.out.println("DEBUG: Asset " + asset.getAssetId() + " has companyId: " + asset.getCompanyId());
        }
        
        return ResponseEntity.ok(assets);
    }
    
    /**
     * Get all assets with detailed information for the authenticated user's company
     * @return List of assets with detailed information for the user's company only
     */
    @GetMapping("/detailed")
    public ResponseEntity<List<AssetResponseDTO>> getAllAssetsDetailed() {
        String companyId = extractCompanyIdFromJWT();
        List<Asset> assets = assetService.getAllAssetsByCompany(companyId);
        List<AssetResponseDTO> detailedAssets = assetMapper.toResponseDTOList(assets, null, null, null);
        return ResponseEntity.ok(detailedAssets);
    }

    /**
     * Get asset by Asset ID (e.g., IT-LAP-1000, D-03-3001)
     * This endpoint takes precedence over the generic {id} endpoint for asset IDs
     * @param assetId Asset ID (e.g., IT-LAP-1000)
     * @return Asset details
     */
    @GetMapping("/by-asset-id/{assetId}")
    public ResponseEntity<Asset> getAssetByAssetIdDirect(@PathVariable String assetId) {
        try {
            String companyId = extractCompanyIdFromJWT();
            Asset asset = assetService.getAssetByAssetId(companyId, assetId);
            return ResponseEntity.ok(asset);
        } catch (Exception e) {
            System.err.println("Error in getAssetByAssetIdDirect endpoint with assetId: " + assetId + ", Error: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Get asset by Asset ID - Alternative endpoint for direct asset ID lookup
     * This endpoint will work for asset IDs like IT-LAP-1000
     * @param assetId Asset ID (e.g., IT-LAP-1000)
     * @return Asset details
     */
    @GetMapping("/asset-id/{assetId}")
    public ResponseEntity<Asset> getAssetByAssetIdAlternative(@PathVariable String assetId) {
        try {
            String companyId = extractCompanyIdFromJWT();
            Asset asset = assetService.getAssetByAssetId(companyId, assetId);
            return ResponseEntity.ok(asset);
        } catch (Exception e) {
            System.err.println("Error in getAssetByAssetIdAlternative endpoint with assetId: " + assetId + ", Error: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Get asset by Asset ID - Direct lookup endpoint
     * This endpoint will work for asset IDs like IT-LAP-1000
     * @param assetId Asset ID (e.g., IT-LAP-1000)
     * @return Asset details
     */
    @GetMapping("/lookup/{assetId}")
    public ResponseEntity<Asset> getAssetByAssetIdLookup(@PathVariable String assetId) {
        try {
            String companyId = extractCompanyIdFromJWT();
            Asset asset = assetService.getAssetByAssetId(companyId, assetId);
            return ResponseEntity.ok(asset);
        } catch (Exception e) {
            System.err.println("Error in getAssetByAssetIdLookup endpoint with assetId: " + assetId + ", Error: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Get asset by MongoDB ID or Asset ID (auto-detects format)
     * 
     * This endpoint automatically detects whether the provided ID is:
     * - An asset ID (e.g., "IT-LAP-1000", "D-03-3001") - contains letters and hyphens
     * - A MongoDB ObjectId (e.g., "507f1f77bcf86cd799439011") - 24-character hex string
     * 
     * @param id MongoDB Asset ID or Asset ID (e.g., IT-LAP-1000)
     * @return Asset details
     */
    @GetMapping("/{id}")
    public ResponseEntity<Asset> getAssetById(@PathVariable String id) {
        try {
            // Debug logging
            System.out.println("DEBUG: Processing request for id: " + id);
            System.out.println("DEBUG: id.matches(\".*[A-Za-z].*\") = " + id.matches(".*[A-Za-z].*"));
            System.out.println("DEBUG: id.contains(\"-\") = " + id.contains("-"));
            
            // Check if this looks like an asset ID
            // Asset ID: contains letters and hyphens, NOT a 24-character hex string (MongoDB ObjectId)
            // Examples: "IT-LAP-1000", "D-03-3001"
            if (id.matches(".*[A-Za-z].*") && id.contains("-") && !id.matches("^[a-f0-9]{24}$")) {
                System.out.println("DEBUG: Detected as Asset ID, calling getAssetByAssetId");
                // This looks like an asset ID, use the asset ID endpoint
                String companyId = extractCompanyIdFromJWT();
                System.out.println("DEBUG: Extracted companyId: " + companyId);
                System.out.println("DEBUG: Searching for asset with companyId: " + companyId + " and assetId: " + id);
                Asset asset = assetService.getAssetByAssetId(companyId, id);
                System.out.println("DEBUG: Found asset: " + (asset != null ? asset.getAssetId() : "null"));
                return ResponseEntity.ok(asset);
            } else {
                System.out.println("DEBUG: Detected as MongoDB ID, calling getAssetById");
                // This looks like a MongoDB ID, use the MongoDB ID endpoint
                Asset asset = assetService.getAssetById(id);
                return ResponseEntity.ok(asset);
            }
        } catch (Exception e) {
            // Log the error for debugging
            System.err.println("Error in getAssetById endpoint with id: " + id + ", Error: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Get asset by Asset ID (auto-generated ID like D-03-3001)
     * @param assetId Asset ID (e.g., D-03-3001)
     * @return Asset details
     */
    @GetMapping("/asset/{assetId}")
    public ResponseEntity<Asset> getAssetByAssetId(@PathVariable String assetId) {
        String companyId = extractCompanyIdFromJWT();
        Asset asset = assetService.getAssetByAssetId(companyId, assetId);
        return ResponseEntity.ok(asset);
    }
    
    /**
     * Get asset by Asset ID with detailed information
     * @param assetId Asset ID (e.g., D-03-3001)
     * @return Asset details with category, location, and status information
     */
    @GetMapping("/asset/{assetId}/detailed")
    public ResponseEntity<AssetResponseDTO> getAssetByAssetIdDetailed(@PathVariable String assetId) {
        String companyId = extractCompanyIdFromJWT();
        Asset asset = assetService.getAssetByAssetId(companyId, assetId);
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
        String companyId = extractCompanyIdFromJWT();
        Asset updated = assetService.patchAssetByAssetId(companyId, assetId, asset, null);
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
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> createAsset(
            @RequestBody String assetJson) throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        AssetDTO assetDTO = mapper.readValue(assetJson, AssetDTO.class);
        String companyId = extractCompanyIdFromJWT();
        // Validate category exists if provided
        if (assetDTO.getCategoryId() != null) {
            assetSettingService.getCategoryByCategoryIdForCompany(companyId, assetDTO.getCategoryId());
        }

        Asset asset = assetMapper.toModel(assetDTO);
        // Force company scoping from JWT
        asset.setCompanyId(companyId);
        Asset saved = assetService.createAsset(asset);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Asset created successfully",
                "assetId", saved.getAssetId(),
                "asset", assetMapper.toResponseDTO(saved, null, null, null, null, null)
        ));
    }

    /**
     * Backward-compatible: accept multipart with only the 'asset' JSON part (no file upload).
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> createAssetMultipart(
            @RequestPart("asset") String assetJson) throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        AssetDTO assetDTO = mapper.readValue(assetJson, AssetDTO.class);
        String companyId = extractCompanyIdFromJWT();
        if (assetDTO.getCategoryId() != null) {
            assetSettingService.getCategoryByCategoryIdForCompany(companyId, assetDTO.getCategoryId());
        }

        Asset asset = assetMapper.toModel(assetDTO);
        asset.setCompanyId(companyId);
        Asset saved = assetService.createAsset(asset);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Asset created successfully",
                "assetId", saved.getAssetId(),
                "asset", assetMapper.toResponseDTO(saved, null, null, null, null, null)
        ));
    }


    /**
     * Auto-generate next asset ID with detailed information for frontend display
     * This endpoint provides comprehensive details about the next asset ID generation
     */
    @GetMapping("/auto-generate-next-id")
    public ResponseEntity<Map<String, Object>> autoGenerateNextAssetId(
            @RequestParam String subcategoryId) {
        try {
            String companyId = extractCompanyIdFromJWT();
            
            // Get detailed information about next asset ID
            Map<String, String> result = assetService.suggestLastAndNextAssetId(companyId, null, subcategoryId);
            
            // Get subcategory details for better context
            AssetSubCategoryGetDTO sub = assetSettingService.getSubCategoryBySubCategoryIdForCompany(companyId, subcategoryId);
            String subcategoryName = sub != null ? sub.getName() : "Unknown";
            String prefix = sub != null ? sub.getPrefix() : "";
            
            // Build comprehensive response
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("nextAssetId", result.get("nextAssetId"));
            response.put("lastAssetId", result.get("lastAssetId"));
            response.put("prefix", result.get("prefix"));
            response.put("subcategoryId", subcategoryId);
            response.put("subcategoryName", subcategoryName);
            response.put("companyId", companyId);
            
            // Add generation logic explanation for frontend display
            if (result.get("lastAssetId") != null) {
                response.put("logic", "Incremented from last asset: " + result.get("lastAssetId") + " → " + result.get("nextAssetId"));
            } else {
                response.put("logic", "Using initial suffix from subcategory configuration");
            }
            
            return ResponseEntity.ok(response);
            
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", e.getMessage()
            ));
        }
    }

    /**
     * Get next asset ID when user selects subcategory (frontend-friendly)
     * This endpoint is designed to be called when user selects a subcategory in the UI
     */
    @GetMapping("/next-id/on-subcategory-select")
    public ResponseEntity<Map<String, Object>> getNextIdOnSubcategorySelect(
            @RequestParam String subcategoryId) {
        try {
            String companyId = extractCompanyIdFromJWT();
            
            // Get the next asset ID
            String nextAssetId = assetService.suggestNextAssetIdForSubcategory(companyId, subcategoryId);
            
            // Get subcategory details
            AssetSubCategoryGetDTO sub = assetSettingService.getSubCategoryBySubCategoryIdForCompany(companyId, subcategoryId);
            String subcategoryName = sub != null ? sub.getName() : "Unknown";
            String prefix = sub != null ? sub.getPrefix() : "";
            
            // Simple response for frontend display
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("nextAssetId", nextAssetId);
            response.put("subcategoryName", subcategoryName);
            response.put("prefix", prefix);
            response.put("message", "Next asset ID generated successfully");
            
            return ResponseEntity.ok(response);
            
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", e.getMessage()
            ));
        }
    }

    /**
     * Upload a document for the create-new-asset modal.
     * Returns the uploaded file URL so FE can attach it in the subsequent create call.
     */
    @PostMapping(value = {"/upload-document", "/upload-doc"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadAssetDocument(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "ownerId", required = false) String ownerId
    ) {
        String companyId = extractCompanyIdFromJWT();
        // Prefer explicit ownerId if provided, else scope by company
        String groupingKey = (ownerId != null && !ownerId.trim().isEmpty()) ? ownerId.trim() : companyId;
        String url = minioService.uploadAssetDocument(file, groupingKey);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "url", url
        ));
    }
    
    /**
     * Create a new asset with DTO validation and category integration.
     * @param assetDTO Asset DTO with validation
     * @param invoiceScan Multipart file for invoice scan
     * @return ResponseEntity with message and assetId
     */
    @PostMapping(value = "/create", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> createAssetWithDTO(
            @RequestBody AssetDTO assetDTO) {
        try {
            String companyId = extractCompanyIdFromJWT();
            // Validate category exists
            if (assetDTO.getCategoryId() != null) {
                assetSettingService.getCategoryByCategoryIdForCompany(companyId, assetDTO.getCategoryId());
            }
            
            Asset asset = assetMapper.toModel(assetDTO);
            // Force company scoping from JWT
            asset.setCompanyId(companyId);
            Asset saved = assetService.createAsset(asset);
            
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
     * Backward-compatible: accept multipart with only the 'asset' DTO part (no file upload).
     */
    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> createAssetWithDTOMultipart(
            @RequestPart("asset") AssetDTO assetDTO) {
        try {
            String companyId = extractCompanyIdFromJWT();
            if (assetDTO.getCategoryId() != null) {
                assetSettingService.getCategoryByCategoryIdForCompany(companyId, assetDTO.getCategoryId());
            }

            Asset asset = assetMapper.toModel(assetDTO);
            asset.setCompanyId(companyId);
            Asset saved = assetService.createAsset(asset);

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
    @PostMapping(value = "/create-enhanced", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> createAssetEnhanced(
            @RequestBody AssetCreateRequestDTO requestDTO) {
        try {
            String companyId = extractCompanyIdFromJWT();
            // Enforce companyId from JWT on request DTO
            requestDTO.setCompanyId(companyId);
            Asset createdAsset = assetService.createAssetWithDynamicForm(requestDTO);
            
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
     * Backward-compatible: accept multipart with only the 'asset' request part (no file upload).
     */
    @PostMapping(value = "/create-enhanced", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> createAssetEnhancedMultipart(
            @RequestPart("asset") AssetCreateRequestDTO requestDTO) {
        try {
            String companyId = extractCompanyIdFromJWT();
            requestDTO.setCompanyId(companyId);
            Asset createdAsset = assetService.createAssetWithDynamicForm(requestDTO);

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
            String companyId = extractCompanyIdFromJWT();
            AssetEnhancedResponseDTO enhancedAsset = assetService.getAssetEnhanced(companyId, assetId);
            return ResponseEntity.ok(enhancedAsset);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get asset history timeline events
     */
    @GetMapping("/{assetId}/history")
    public ResponseEntity<List<com.medhir.rest.model.assets.AssetHistoryEvent>> getAssetHistory(@PathVariable String assetId) {
        String companyId = extractCompanyIdFromJWT();
        return ResponseEntity.ok(assetHistoryService.getHistory(companyId, assetId));
    }
    
    /**
     * Get all assets with enhanced response for the authenticated user's company
     * @return List of enhanced asset responses for the user's company only
     */
    @GetMapping("/enhanced")
    public ResponseEntity<List<AssetEnhancedResponseDTO>> getAllAssetsEnhanced() {
        String companyId = extractCompanyIdFromJWT();
        List<AssetEnhancedResponseDTO> enhancedAssets = assetService.getAllAssetsEnhancedByCompany(companyId);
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
            String companyId = extractCompanyIdFromJWT();
            Asset updatedAsset = assetService.updateAssetWithDynamicForm(companyId, assetId, requestDTO, invoiceScan);
            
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
            String companyId = extractCompanyIdFromJWT();
            assetService.softDeleteAsset(companyId, assetId);
            return ResponseEntity.ok(Map.of("message", "Asset deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Get assets by category ID for the authenticated user's company
     * @param categoryId Category ID
     * @return List of assets in the specified category for the user's company only
     */
    @GetMapping("/category/{categoryId}")
    public ResponseEntity<List<Asset>> getAssetsByCategory(@PathVariable String categoryId) {
        String companyId = extractCompanyIdFromJWT();
        List<Asset> assets = assetService.getAssetsByCategoryForCompany(companyId, categoryId);
        return ResponseEntity.ok(assets);
    }
    
    /**
     * Get assets by company (DEPRECATED - use company-isolated endpoints instead)
     * @param companyId Company ID
     * @return List of assets for the company
     * @deprecated This endpoint exposes companyId as path parameter - security risk
     */
    @Deprecated
    @GetMapping("/company/{companyId}")
    public ResponseEntity<List<Asset>> getAssetsByCompany(@PathVariable String companyId) {
        try {
            // Validate that the requested companyId matches the authenticated user's company
            String authenticatedCompanyId = extractCompanyIdFromJWT();
            if (!authenticatedCompanyId.equals(companyId)) {
                return ResponseEntity.status(403).body(null);
            }
            
            List<Asset> companyAssets = assetService.getAssetsByCompany(companyId);
            return ResponseEntity.ok(companyAssets);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }
    
    /**
     * Get assets by company with enhanced response (DEPRECATED - use company-isolated endpoints instead)
     * @param companyId Company ID
     * @return List of enhanced asset responses for the company
     * @deprecated This endpoint exposes companyId as path parameter - security risk
     */
    @Deprecated
    @GetMapping("/company/{companyId}/enhanced")
    public ResponseEntity<List<AssetEnhancedResponseDTO>> getAssetsByCompanyEnhanced(@PathVariable String companyId) {
        try {
            // Validate that the requested companyId matches the authenticated user's company
            String authenticatedCompanyId = extractCompanyIdFromJWT();
            if (!authenticatedCompanyId.equals(companyId)) {
                return ResponseEntity.status(403).body(null);
            }
            
            List<AssetEnhancedResponseDTO> companyAssets = assetService.getAssetsByCompanyEnhanced(companyId);
            return ResponseEntity.ok(companyAssets);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    //   Get asset invoice file URL
    @GetMapping("/{id}/invoice-url")
    public ResponseEntity<Map<String, String>> getAssetInvoiceUrl(@PathVariable String id) {
        Asset asset;
        // Check if this looks like an asset ID (contains letters and hyphens)
        if (id.matches(".*[A-Za-z].*") && id.contains("-")) {
            // This looks like an asset ID, use the asset ID endpoint
            String companyId = extractCompanyIdFromJWT();
            asset = assetService.getAssetByAssetId(companyId, id);
        } else {
            // This looks like a MongoDB ID, use the MongoDB ID endpoint
            asset = assetService.getAssetById(id);
        }
        
        if (asset.getInvoiceScanUrl() != null && !asset.getInvoiceScanUrl().isEmpty()) {
            return ResponseEntity.ok(Map.of("invoiceUrl", asset.getInvoiceScanUrl()));
        } else {
            return ResponseEntity.ok(Map.of("invoiceUrl", null));
        }
    }

    //  Download asset invoice file
    @GetMapping("/{id}/invoice-download")
    public ResponseEntity<?> downloadAssetInvoice(@PathVariable String id) {
        Asset asset;
        // Check if this looks like an asset ID (contains letters and hyphens)
        if (id.matches(".*[A-Za-z].*") && id.contains("-")) {
            // This looks like an asset ID, use the asset ID endpoint
            String companyId = extractCompanyIdFromJWT();
            asset = assetService.getAssetByAssetId(companyId, id);
        } else {
            // This looks like a MongoDB ID, use the MongoDB ID endpoint
            asset = assetService.getAssetById(id);
        }
        
        if (asset.getInvoiceScanUrl() != null && !asset.getInvoiceScanUrl().isEmpty()) {
            // TODO: Implement proper download functionality using streamImageFromMinio or create downloadFile method
            return ResponseEntity.status(501).body("Download functionality not implemented");
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // New endpoints for category and custom form integration
    
    /**
     * Get assets with custom form data
     * @param assetId Asset ID
     * @return Asset with custom form data
     */
    @GetMapping("/{assetId}/with-custom-forms")
    public ResponseEntity<Map<String, Object>> getAssetWithCustomForms(@PathVariable String assetId) {
        String companyId = extractCompanyIdFromJWT();
        Map<String, Object> assetWithForms = assetService.getAssetWithCustomForms(companyId, assetId);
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
        String companyId = extractCompanyIdFromJWT();
        Asset updated = assetService.updateAssetCustomFields(companyId, assetId, customFields);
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
        String companyId = extractCompanyIdFromJWT();
        Map<String, Object> validationResult = assetService.validateAsset(companyId, assetId);
        return ResponseEntity.ok(validationResult);
    }

    private String extractCompanyIdFromJWT() {
        try {
            System.out.println("DEBUG: extractCompanyIdFromJWT called");
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null) {
                System.err.println("DEBUG: Authentication is null");
                throw new RuntimeException("Authentication not found - user may not be logged in");
            }
            
            System.out.println("DEBUG: Authentication details: " + authentication.getDetails());
            Object details = authentication.getDetails();
            if (!(details instanceof Map)) {
                System.err.println("DEBUG: Authentication details is not a Map: " + details.getClass().getSimpleName());
                throw new RuntimeException("Invalid authentication details format");
            }
            
            Map<?, ?> detailsMap = (Map<?, ?>) details;
            System.out.println("DEBUG: Authentication details map: " + detailsMap);
            
            String companyId = (String) detailsMap.get("companyId");
            System.out.println("DEBUG: Extracted companyId: " + companyId);
            
            if (companyId == null || companyId.trim().isEmpty()) {
                System.err.println("DEBUG: Company ID is null or empty");
                throw new RuntimeException("Company ID not found in authentication details");
            }
            
            System.out.println("DEBUG: Successfully extracted companyId: " + companyId);
            return companyId;
        } catch (Exception e) {
            System.err.println("DEBUG: Error extracting companyId from JWT: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }
} 