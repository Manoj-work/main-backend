package com.medhir.rest.controller.assets;

import com.medhir.rest.service.assets.AssetSettingService;
import com.medhir.rest.model.assets.Category;
import com.medhir.rest.model.assets.Location;
import com.medhir.rest.model.assets.StatusLabel;
import com.medhir.rest.model.assets.CustomField;

import com.medhir.rest.dto.assets.CategoryDTO;
import com.medhir.rest.dto.assets.LocationDTO;
import com.medhir.rest.dto.assets.LocationGetDTO;
import com.medhir.rest.dto.assets.StatusLabelDTO;
import com.medhir.rest.dto.assets.StatusLabelGetDTO;
import com.medhir.rest.dto.assets.CustomFieldDTO;
import com.medhir.rest.dto.assets.CategoryGetDTO;
import com.medhir.rest.dto.assets.AssetSubCategoryDTO;
import com.medhir.rest.dto.assets.AssetSubCategoryGetDTO;

import com.medhir.rest.service.assets.AssetIdGeneratorService;
import com.medhir.rest.model.assets.Category.AssetSubCategory;
import com.medhir.rest.repository.assets.AssetSubCategoryRepository;
import com.medhir.rest.mapper.assets.AssetSubCategoryMapper;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import com.medhir.rest.utils.MinioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.ArrayList;
import java.util.HashMap;
import com.medhir.rest.exception.BadRequestException;
import com.medhir.rest.exception.ResourceNotFoundException;

import com.medhir.rest.repository.assets.CustomFieldRepository;
import com.medhir.rest.repository.assets.CategoryRepository;
import com.medhir.rest.mapper.assets.CustomFieldMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.Map;
import com.medhir.rest.mapper.assets.CategoryMapper;

@RestController
@RequestMapping("/api/asset-settings")
public class AssetSettingController {
    
    @Autowired
    private AssetSettingService assetSettingService;
    
    @Autowired
    private AssetIdGeneratorService assetIdGeneratorService;
    
    @Autowired
    private AssetSubCategoryRepository assetSubCategoryRepository;

    @Autowired
    private AssetSubCategoryMapper assetSubCategoryMapper;

    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;

    @Autowired
    private MinioService minioService;

    @Autowired
    private CustomFieldRepository customFieldRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private CustomFieldMapper customFieldMapper;

    @Autowired
    private CategoryMapper categoryMapper;

    // Category endpoints
    @GetMapping("/categories")
    public ResponseEntity<List<CategoryGetDTO>> getAllCategories() {
        String companyId = extractCompanyIdFromJWT();
        List<CategoryGetDTO> categories = assetSettingService.getAllCategories(companyId);
        return ResponseEntity.ok(categories);
    }
    


    @GetMapping("/categories/debug")
    public ResponseEntity<Map<String, Object>> getCategoriesDebugInfo() {
        try {
            String companyId = extractCompanyIdFromJWT();
            List<CategoryGetDTO> categories = assetSettingService.getAllCategories(companyId);
            
            // Add detailed debug information
            List<Map<String, Object>> debugInfo = categories.stream()
                .map(cat -> {
                    Map<String, Object> info = new HashMap<>();
                    info.put("categoryId", cat.getCategoryId() != null ? cat.getCategoryId() : "null");
                    info.put("name", cat.getName() != null ? cat.getName() : "null");
                    info.put("categoryCode", cat.getCategoryCode() != null ? cat.getCategoryCode() : "null");
                    info.put("isActive", cat.getIsActive() != null ? cat.getIsActive() : false);
                    info.put("deleteUrl", "/api/asset-settings/categories/" + cat.getCategoryId());
                    info.put("note", "Use categoryId for DELETE requests");
                    return info;
                })
                .collect(Collectors.toList());
            
            Map<String, Object> response = new HashMap<>();
            response.put("companyId", companyId);
            response.put("totalCategories", categories.size());
            response.put("categories", debugInfo);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            errorResponse.put("timestamp", java.time.LocalDateTime.now().toString());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    private String extractCompanyIdFromJWT() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null) {
                throw new RuntimeException("Authentication not found - user may not be logged in");
            }
            
            Object details = authentication.getDetails();
            if (details == null) {
                throw new RuntimeException("Authentication details are null");
            }
            
            if (details instanceof Map) {
                Map<String, Object> detailsMap = (Map<String, Object>) details;
                String companyId = (String) detailsMap.get("companyId");
                if (companyId == null || companyId.trim().isEmpty()) {
                    throw new RuntimeException("Company ID not found in authentication details");
                }
                return companyId;
            }
            
            throw new RuntimeException("Invalid authentication details format: " + details.getClass().getSimpleName());
        } catch (Exception e) {
            System.err.println("Error extracting company ID from JWT: " + e.getMessage());
            throw e;
        }
    }

    private String extractUserIdFromJWT() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null) {
                throw new RuntimeException("Authentication not found - user may not be logged in");
            }
            
            Object details = authentication.getDetails();
            if (details == null) {
                throw new RuntimeException("Authentication details are null");
            }
            
            if (details instanceof Map) {
                Map<String, Object> detailsMap = (Map<String, Object>) details;
                String employeeId = (String) detailsMap.get("employeeId");
                if (employeeId == null || employeeId.trim().isEmpty()) {
                    throw new RuntimeException("Employee ID not found in authentication details");
                }
                return employeeId;
            }
            
            throw new RuntimeException("Invalid authentication details format: " + details.getClass().getSimpleName());
        } catch (Exception e) {
            System.err.println("Error extracting user ID from JWT: " + e.getMessage());
            throw e;
        }
    }

    @GetMapping("/categories/{categoryId}")
    public ResponseEntity<CategoryGetDTO> getCategoryByCategoryId(@PathVariable String categoryId) {
        String companyId = extractCompanyIdFromJWT();
        CategoryGetDTO category = assetSettingService.getCategoryByCategoryIdForCompany(companyId, categoryId);
        return ResponseEntity.ok(category);
    }

    @PostMapping("/categories")
    public ResponseEntity<Map<String, Object>> createCategory(@RequestBody CategoryDTO categoryDTO) {
        try {
            // Input validation
            if (categoryDTO == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Request body cannot be null",
                    "timestamp", java.time.LocalDateTime.now().toString()
                ));
            }
            
            if (categoryDTO.getName() == null || categoryDTO.getName().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Category name is required",
                    "timestamp", java.time.LocalDateTime.now().toString()
                ));
            }
            
            String companyId = extractCompanyIdFromJWT();
            String userId = extractUserIdFromJWT();
            
            System.out.println("Creating category for company: " + companyId + " by user: " + userId);
            System.out.println("Category data: " + categoryDTO.toString());
            
            Category created = assetSettingService.createCategory(categoryDTO, companyId, userId);
            
            System.out.println("Category created with ID: " + created.getCategoryId() + " for company: " + created.getCompanyId());
            
            CategoryGetDTO dto = assetSettingService.mapCategoryToGetDTO(created);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Category created successfully");
            response.put("companyId", companyId);
            response.put("data", dto);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error creating category: " + e.getMessage());
            System.err.println("Exception class: " + e.getClass().getSimpleName());
            e.printStackTrace();
            
            // Return more detailed error information
            return ResponseEntity.status(500).body(Map.of(
                "error", e.getMessage() != null ? e.getMessage() : "Unknown error occurred",
                "errorType", e.getClass().getSimpleName(),
                "timestamp", java.time.LocalDateTime.now().toString()
            ));
        }
    }

    @PatchMapping("/categories/{categoryId}")
    public ResponseEntity<Map<String, String>> updateCategory(@PathVariable String categoryId, @RequestBody CategoryDTO categoryDTO) {
        String companyId = extractCompanyIdFromJWT();
        assetSettingService.updateCategoryByCategoryIdForCompany(categoryId, categoryDTO, companyId);
        return ResponseEntity.ok(Map.of("message", "Updated successfully"));
    }

    @PatchMapping("/categories/batch")
    public ResponseEntity<Map<String, String>> updateCategoriesBatch(@RequestBody List<CategoryDTO> categoryDTOs) {
        String companyId = extractCompanyIdFromJWT();
        assetSettingService.updateCategoriesBatchForCompany(companyId, categoryDTOs);
        return ResponseEntity.ok(Map.of("message", "Categories updated successfully"));
    }

    @DeleteMapping("/categories/{categoryId}")
    public ResponseEntity<Map<String, String>> deleteCategory(@PathVariable String categoryId) {
        try {
            System.out.println("Attempting to delete category with categoryId: " + categoryId);
            
            // First, check if the category exists
            try {
                String companyId = extractCompanyIdFromJWT();
                CategoryGetDTO existingCategory = assetSettingService.getCategoryByCategoryIdForCompany(companyId, categoryId);
                System.out.println("Found category: " + existingCategory.getName() + " with CategoryID: " + existingCategory.getCategoryId());
            } catch (Exception e) {
                System.out.println("Category not found: " + e.getMessage());
                return ResponseEntity.status(404).body(Map.of("error", "Category not found with categoryId: " + categoryId));
            }
            
            assetSettingService.deleteCategoryByCategoryId(categoryId);
            System.out.println("Category deleted successfully: " + categoryId);
            return ResponseEntity.ok(Map.of("message", "Deleted successfully"));
        } catch (BadRequestException e) {
            System.out.println("Bad request while deleting category: " + e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            System.out.println("Error deleting category: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred while deleting the category: " + e.getMessage()));
        }
    }

    // Sub-Category endpoints (consolidated with categories)
    @GetMapping("/categories/{categoryId}/sub-categories")
    public ResponseEntity<List<AssetSubCategoryGetDTO>> getSubCategoriesByCategoryId(@PathVariable String categoryId) {
        List<AssetSubCategoryGetDTO> subCategories = assetSettingService.getSubCategoriesByCategoryId(categoryId);
        return ResponseEntity.ok(subCategories);
    }

    @GetMapping("/subcategories/{subCategoryId}")
    public ResponseEntity<AssetSubCategoryGetDTO> getSubCategoryBySubCategoryId(@PathVariable String subCategoryId) {
        String companyId = extractCompanyIdFromJWT();
        AssetSubCategoryGetDTO subCategory = assetSettingService.getSubCategoryBySubCategoryIdForCompany(companyId, subCategoryId);
        return ResponseEntity.ok(subCategory);
    }

    @PostMapping("/categories/{categoryId}/sub-categories")
    public ResponseEntity<Map<String, Object>> createSubCategory(
            @PathVariable String categoryId,
            @RequestBody AssetSubCategoryDTO subCategoryDTO) {
        try {
            // Input validation
            if (subCategoryDTO == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Request body cannot be null",
                    "timestamp", java.time.LocalDateTime.now().toString()
                ));
            }
            
            if (subCategoryDTO.getName() == null || subCategoryDTO.getName().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Sub-category name is required",
                    "timestamp", java.time.LocalDateTime.now().toString()
                ));
            }
            
            String companyId = extractCompanyIdFromJWT();
            String userId = extractUserIdFromJWT();
            
            System.out.println("Creating sub-category for categoryId: " + categoryId + " by user: " + userId);
            System.out.println("Sub-category data: " + subCategoryDTO.toString());
            
            AssetSubCategoryGetDTO created = assetSettingService.createSubCategory(categoryId, subCategoryDTO, companyId, userId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Sub-category created successfully");
            response.put("companyId", companyId);
            response.put("data", created);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error creating sub-category: " + e.getMessage());
            System.err.println("Exception class: " + e.getClass().getSimpleName());
            e.printStackTrace();
            
            // Return more detailed error information
            return ResponseEntity.status(500).body(Map.of(
                "error", e.getMessage() != null ? e.getMessage() : "Unknown error occurred",
                "errorType", e.getClass().getSimpleName(),
                "timestamp", java.time.LocalDateTime.now().toString(),
                "categoryId", categoryId
            ));
        }
    }

    @PatchMapping("/sub-categories/{subCategoryId}")
    public ResponseEntity<AssetSubCategoryGetDTO> updateSubCategory(
            @PathVariable String subCategoryId,
            @RequestBody AssetSubCategoryDTO subCategoryDTO) {
        String userId = extractUserIdFromJWT();
        AssetSubCategoryGetDTO updated = assetSettingService.getSubCategoryBySubCategoryIdForCompany(extractCompanyIdFromJWT(), subCategoryId);
        assetSettingService.updateSubCategoryBySubCategoryId(subCategoryId, subCategoryDTO, userId);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/sub-categories/{subCategoryId}")
    public ResponseEntity<Map<String, String>> deleteSubCategory(@PathVariable String subCategoryId) {
        try {
            assetSettingService.deleteSubCategoryBySubCategoryId(subCategoryId);
            return ResponseEntity.ok(Map.of("message", "Sub-category deleted successfully"));
        } catch (BadRequestException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred while deleting the sub-category: " + e.getMessage()));
        }
    }

    // Location endpoints
    /**
     * Get all locations for the authenticated user's company
     * @return List of locations for the user's company only
     */
    @GetMapping("/locations")
    public ResponseEntity<List<LocationGetDTO>> getAllLocations() {
        String companyId = extractCompanyIdFromJWT();
        List<LocationGetDTO> locations = assetSettingService.getAllLocationsByCompany(companyId);
        return ResponseEntity.ok(locations);
    }

    /**
     * Get location by locationId for the authenticated user's company
     * @param locationId Location ID
     * @return Location for the user's company only
     */
    @GetMapping("/locations/{locationId}")
    public ResponseEntity<LocationGetDTO> getLocationByLocationId(@PathVariable String locationId) {
        String companyId = extractCompanyIdFromJWT();
        LocationGetDTO location = assetSettingService.getLocationByLocationIdForCompany(companyId, locationId);
        return ResponseEntity.ok(location);
    }

    @PostMapping("/locations")
    public ResponseEntity<Map<String, Object>> createLocation(@RequestBody LocationDTO locationDTO) {
        try {
            // Extract company ID from JWT and set it in the DTO
            String companyId = extractCompanyIdFromJWT();
            locationDTO.setCompanyId(companyId);
            
            Location createdLocation = assetSettingService.createLocation(locationDTO);
            
            // Map to DTO for response
            LocationGetDTO responseDTO = new LocationGetDTO();
            responseDTO.setLocationId(createdLocation.getLocationId());
            responseDTO.setCompanyId(createdLocation.getCompanyId());
            responseDTO.setName(createdLocation.getName());
            responseDTO.setIsActive(createdLocation.getIsActive());
            responseDTO.setCreatedBy(createdLocation.getCreatedBy());
            responseDTO.setUpdatedBy(createdLocation.getUpdatedBy());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Location created successfully");
            response.put("companyId", createdLocation.getCompanyId());
            response.put("data", responseDTO);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", e.getMessage());
            errorResponse.put("timestamp", java.time.LocalDateTime.now().toString());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    @PatchMapping("/locations/{locationId}")
    public ResponseEntity<Map<String, String>> updateLocation(@PathVariable String locationId, @RequestBody LocationDTO locationDTO) {
        String companyId = extractCompanyIdFromJWT();
        assetSettingService.updateLocationByLocationIdForCompany(locationId, locationDTO, companyId);
        return ResponseEntity.ok(Map.of("message", "Updated successfully"));
    }

    @PatchMapping("/locations/batch")
    public ResponseEntity<Map<String, String>> updateLocationsBatch(@RequestBody List<LocationDTO> locationDTOs) {
        String companyId = extractCompanyIdFromJWT();
        assetSettingService.updateLocationsBatchForCompany(companyId, locationDTOs);
        return ResponseEntity.ok(Map.of("message", "Locations updated successfully"));
    }

    @DeleteMapping("/locations/{locationId}")
    public ResponseEntity<Map<String, String>> deleteLocation(@PathVariable String locationId) {
        assetSettingService.deleteLocationByLocationId(locationId);
        return ResponseEntity.ok(Map.of("message", "Deleted successfully"));
    }

    // Status Label endpoints
    /**
     * Get all status labels for the authenticated user's company
     * @return List of status labels for the user's company only
     */
    @GetMapping("/status-labels")
    public ResponseEntity<Map<String, Object>> getAllStatusLabels() {
        try {
            String companyId = extractCompanyIdFromJWT();
            List<StatusLabelGetDTO> statusLabels = assetSettingService.getAllStatusLabelsByCompany(companyId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Status labels retrieved successfully");
            response.put("count", statusLabels.size());
            response.put("data", statusLabels);
            
            // Add helpful information for frontend debugging
            List<Map<String, Object>> deleteInfo = statusLabels.stream()
                .map(label -> {
                    Map<String, Object> info = new HashMap<>();
                    info.put("statusLabelId", label.getStatusLabelId());
                    info.put("name", label.getName());
                    info.put("deleteUrl", "/api/asset-settings/status-labels/" + label.getStatusLabelId());
                    info.put("method", "DELETE");
                    return info;
                })
                .collect(Collectors.toList());
            response.put("deleteInfo", deleteInfo);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", e.getMessage());
            errorResponse.put("timestamp", java.time.LocalDateTime.now().toString());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
    
    /**
     * Get status label by statusLabelId for the authenticated user's company
     * @param statusLabelId Status Label ID
     * @return Status Label for the user's company only
     */
    @GetMapping("/status-labels/{statusLabelId}")
    public ResponseEntity<Object> getStatusLabelByStatusLabelId(@PathVariable String statusLabelId) {
        try {
            // Validate the statusLabelId parameter
            if (statusLabelId == null || statusLabelId.trim().isEmpty() || "undefined".equals(statusLabelId)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid status label ID. Please provide a valid status label ID."));
            }
            
            String companyId = extractCompanyIdFromJWT();
            StatusLabelGetDTO statusLabel = assetSettingService.getStatusLabelByStatusLabelIdForCompany(companyId, statusLabelId);
            return ResponseEntity.ok(statusLabel);
        } catch (BadRequestException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred while retrieving the status label: " + e.getMessage()));
        }
    }

    @PostMapping("/status-labels")
    public ResponseEntity<Map<String, Object>> createStatusLabel(@RequestBody StatusLabelDTO statusLabelDTO) {
        try {
            // Extract company ID from JWT and set it in the DTO
            String companyId = extractCompanyIdFromJWT();
            statusLabelDTO.setCompanyId(companyId);
            
            StatusLabel createdStatusLabel = assetSettingService.createStatusLabel(statusLabelDTO);
            
            // Map to DTO for response
            StatusLabelGetDTO responseDTO = new StatusLabelGetDTO();
            responseDTO.setStatusLabelId(createdStatusLabel.getStatusLabelId());
            responseDTO.setCompanyId(createdStatusLabel.getCompanyId());
            responseDTO.setName(createdStatusLabel.getName());
            responseDTO.setColor(createdStatusLabel.getColor());
            responseDTO.setDescription(createdStatusLabel.getDescription());
            responseDTO.setIsSystemDefault(createdStatusLabel.getIsSystemDefault());
            responseDTO.setIsActive(createdStatusLabel.getIsActive());
            responseDTO.setSortOrder(createdStatusLabel.getSortOrder());
            responseDTO.setCreatedBy(createdStatusLabel.getCreatedBy());
            responseDTO.setUpdatedBy(createdStatusLabel.getUpdatedBy());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Status label created successfully");
            response.put("companyId", createdStatusLabel.getCompanyId());
            response.put("data", responseDTO);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", e.getMessage());
            errorResponse.put("timestamp", java.time.LocalDateTime.now().toString());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    @PatchMapping("/status-labels/{statusLabelId}")
    public ResponseEntity<Map<String, String>> updateStatusLabel(@PathVariable String statusLabelId, @RequestBody StatusLabelDTO statusLabelDTO) {
        // Validate the statusLabelId parameter
        if (statusLabelId == null || statusLabelId.trim().isEmpty() || "undefined".equals(statusLabelId)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid status label ID. Please provide a valid status label ID."));
        }
        
        String companyId = extractCompanyIdFromJWT();
        assetSettingService.updateStatusLabelByStatusLabelIdForCompany(statusLabelId, statusLabelDTO, companyId);
        return ResponseEntity.ok(Map.of("message", "Updated successfully"));
    }

    @PatchMapping("/status-labels/batch")
    public ResponseEntity<Map<String, String>> updateStatusLabelsBatch(@RequestBody List<StatusLabelDTO> statusLabelDTOs) {
        String companyId = extractCompanyIdFromJWT();
        assetSettingService.updateStatusLabelsBatchForCompany(companyId, statusLabelDTOs);
        return ResponseEntity.ok(Map.of("message", "Status labels updated successfully"));
    }

    @DeleteMapping("/status-labels/{statusLabelId}")
    public ResponseEntity<Map<String, String>> deleteStatusLabel(@PathVariable String statusLabelId) {
        try {
            System.out.println("DELETE request received for status label with ID: " + statusLabelId);
            
            // Validate the statusLabelId parameter
            if (statusLabelId == null || statusLabelId.trim().isEmpty() || "undefined".equals(statusLabelId)) {
                System.out.println("Invalid status label ID provided: " + statusLabelId);
                Map<String, String> errorResponse = new HashMap<>();
                errorResponse.put("error", "Invalid status label ID. Please provide a valid status label ID.");
                errorResponse.put("receivedId", statusLabelId);
                errorResponse.put("suggestion", "Use the debug endpoint to get valid status label IDs: GET /api/asset-settings/status-labels/debug");
                errorResponse.put("statusCode", "400");
                return ResponseEntity.badRequest().body(errorResponse);
            }
            
            boolean deleted = assetSettingService.deleteStatusLabelByStatusLabelId(statusLabelId);
            if (deleted) {
                System.out.println("Status label deleted successfully: " + statusLabelId);
                return ResponseEntity.ok(Map.of("message", "Deleted successfully"));
            } else {
                System.out.println("Status label not found: " + statusLabelId);
                return ResponseEntity.status(404).body(Map.of("message", "Status label not found"));
            }
        } catch (BadRequestException e) {
            System.out.println("Bad request while deleting status label: " + e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            System.out.println("Error deleting status label: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred while deleting the status label: " + e.getMessage()));
        }
    }

    // Custom Field endpoints
    /**
     * Get all custom fields for the authenticated user's company
     * @return List of custom fields for the user's company only
     */
    @GetMapping("/custom-fields")
    public ResponseEntity<List<CustomField>> getAllCustomFields(@RequestParam(required = false) String categoryId) {
        String companyId = extractCompanyIdFromJWT();
        List<CustomField> customFields;
        
        if (categoryId != null && !categoryId.isEmpty()) {
            // Validate that the category belongs to the user's company
            CategoryGetDTO category = assetSettingService.getCategoryByCategoryIdForCompany(companyId, categoryId);
            customFields = assetSettingService.getCustomFieldsByCategoryId(categoryId);
        } else {
            customFields = assetSettingService.getAllCustomFieldsByCompany(companyId);
        }
        
        return ResponseEntity.ok(customFields);
    }

    /**
     * Get custom fields by category ID for the authenticated user's company
     * @param categoryId Category ID
     * @return List of custom fields for the category (company-validated)
     */
    @GetMapping("/custom-fields/category/{categoryId}")
    public ResponseEntity<List<CustomField>> getCustomFieldsByCategoryId(@PathVariable String categoryId) {
        String companyId = extractCompanyIdFromJWT();
        
        // Validate that the category belongs to the user's company
        CategoryGetDTO category = assetSettingService.getCategoryByCategoryIdForCompany(companyId, categoryId);
        if (!companyId.equals(category.getCompanyId())) {
            return ResponseEntity.status(403).body(null);
        }
        
        List<CustomField> customFields = assetSettingService.getCustomFieldsByCategoryId(categoryId);
        return ResponseEntity.ok(customFields);
    }

    @PostMapping("/custom-fields")
    public ResponseEntity<Map<String, Object>> createCustomField(@RequestBody CustomFieldDTO customFieldDTO) {
        try {
            CustomField createdField = assetSettingService.createCustomField(customFieldDTO);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Custom field created successfully");
            // Get companyId from the category that this custom field belongs to
            String companyId = extractCompanyIdFromJWT();
            response.put("companyId", companyId);
            response.put("data", createdField);
            
            return ResponseEntity.ok(response);
        } catch (BadRequestException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to create custom field"));
        }
    }

    @PatchMapping("/custom-fields/{id}")
    public ResponseEntity<Map<String, String>> updateCustomField(@PathVariable String id, @RequestBody CustomFieldDTO customFieldDTO) {
        assetSettingService.updateCustomField(id, customFieldDTO);
        return ResponseEntity.ok(Map.of("message", "Custom field updated successfully"));
    }

    @PatchMapping("/custom-fields/category/{categoryId}")
    public ResponseEntity<Map<String, String>> updateCustomFieldsBatch(@PathVariable String categoryId, @RequestBody List<CustomFieldDTO> customFieldDTOs) {
        assetSettingService.updateCustomFieldsBatch(categoryId, customFieldDTOs);
        return ResponseEntity.ok(Map.of("message", "Custom fields updated successfully"));
    }

    @DeleteMapping("/custom-fields/{id}")
    public ResponseEntity<Map<String, String>> deleteCustomField(@PathVariable String id) {
        assetSettingService.deleteCustomField(id);
        return ResponseEntity.ok(Map.of("message", "Custom field deleted successfully"));
    }


    
    // Custom Form endpoints - REMOVED to avoid conflict with CustomFormController
    // All custom form endpoints are now handled by CustomFormController

    @GetMapping("/custom-fields/debug/category/{categoryId}")
    public ResponseEntity<Map<String, Object>> debugCustomFieldsByCategory(@PathVariable String categoryId) {
        try {
            List<CustomField> fields = assetSettingService.getCustomFieldsByCategoryId(categoryId);
            return ResponseEntity.ok(Map.of(
                "categoryId", categoryId,
                "fieldCount", fields.size(),
                "fields", fields
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/custom-fields/debug/all")
    public ResponseEntity<Map<String, Object>> debugAllCustomFields() {
        try {
            List<CustomField> allFields = assetSettingService.getAllCustomFields();
            return ResponseEntity.ok(Map.of(
                "totalFields", allFields.size(),
                "fields", allFields
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/status-labels/debug")
    public ResponseEntity<Map<String, Object>> getStatusLabelsDebugInfo() {
        try {
            String companyId = extractCompanyIdFromJWT();
            List<StatusLabelGetDTO> statusLabels = assetSettingService.getAllStatusLabelsByCompany(companyId);
            
            // Add detailed debug information
            List<Map<String, Object>> debugInfo = statusLabels.stream()
                .map(label -> {
                    Map<String, Object> info = new HashMap<>();
                    info.put("statusLabelId", label.getStatusLabelId() != null ? label.getStatusLabelId() : "null");
                    info.put("name", label.getName() != null ? label.getName() : "null");
                    info.put("companyId", label.getCompanyId() != null ? label.getCompanyId() : "null");
                    info.put("isActive", label.getIsActive());
                    info.put("isSystemDefault", label.getIsSystemDefault());
                    info.put("deleteUrl", "/api/asset-settings/status-labels/" + label.getStatusLabelId());
                    info.put("note", "Use statusLabelId for DELETE requests");
                    return info;
                })
                .collect(Collectors.toList());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Status labels debug information");
            response.put("companyId", companyId);
            response.put("count", statusLabels.size());
            response.put("data", debugInfo);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", e.getMessage());
            errorResponse.put("timestamp", java.time.LocalDateTime.now().toString());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }
} 