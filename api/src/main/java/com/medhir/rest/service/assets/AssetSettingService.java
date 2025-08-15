package com.medhir.rest.service.assets;

import com.medhir.rest.model.assets.Category;
import com.medhir.rest.model.assets.Location;
import com.medhir.rest.model.assets.StatusLabel;
import com.medhir.rest.model.assets.CustomField;

import com.medhir.rest.model.assets.Category.AssetSubCategory;
import com.medhir.rest.repository.assets.CategoryRepository;
import com.medhir.rest.repository.assets.LocationRepository;
import com.medhir.rest.repository.assets.StatusLabelRepository;
import com.medhir.rest.repository.assets.CustomFieldRepository;

import com.medhir.rest.repository.assets.AssetSubCategoryRepository;
import com.medhir.rest.mapper.assets.CategoryMapper;
import com.medhir.rest.mapper.assets.LocationMapper;
import com.medhir.rest.mapper.assets.StatusLabelMapper;
import com.medhir.rest.mapper.assets.CustomFieldMapper;

import com.medhir.rest.mapper.assets.AssetSubCategoryMapper;
import com.medhir.rest.dto.assets.CategoryDTO;
import com.medhir.rest.dto.assets.LocationDTO;
import com.medhir.rest.dto.assets.LocationGetDTO;
import com.medhir.rest.dto.assets.StatusLabelDTO;
import com.medhir.rest.dto.assets.StatusLabelGetDTO;
import com.medhir.rest.dto.assets.CustomFieldDTO;

import com.medhir.rest.dto.assets.CategoryGetDTO;
import com.medhir.rest.dto.assets.AssetSubCategoryDTO;
import com.medhir.rest.dto.assets.AssetSubCategoryGetDTO;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import com.medhir.rest.dto.assets.CategoryGetDTO;
import com.medhir.rest.model.assets.CustomForm;
import com.medhir.rest.model.assets.CustomForm.CustomFormData;
import com.medhir.rest.model.assets.CustomForm.CustomFormField;
import com.medhir.rest.repository.assets.CustomFormRepository;
import com.medhir.rest.repository.assets.CustomFormDataRepository;
import com.medhir.rest.repository.assets.AssetRepository;
import com.medhir.rest.mapper.assets.CustomFormMapper;
import com.medhir.rest.mapper.assets.CustomFormDataMapper;
import com.medhir.rest.dto.assets.CustomFormDTO;
import com.medhir.rest.dto.assets.CustomFormFieldDTO;
import com.medhir.rest.dto.assets.CustomFormDataDTO;
import com.medhir.rest.utils.MinioService;
import org.springframework.web.multipart.MultipartFile;
import com.medhir.rest.exception.BadRequestException;
import com.medhir.rest.exception.ResourceNotFoundException;
import java.util.Optional;

@Service
public class AssetSettingService {
    
    @Autowired
    private CategoryRepository categoryRepository;
    
    @Autowired
    private LocationRepository locationRepository;
    
    @Autowired
    private StatusLabelRepository statusLabelRepository;
    
    @Autowired
    private CustomFieldRepository customFieldRepository;
    

    
    @Autowired
    private AssetSubCategoryRepository assetSubCategoryRepository;
    
    @Autowired
    private CategoryMapper categoryMapper;
    
    @Autowired
    private LocationMapper locationMapper;
    
    @Autowired
    private StatusLabelMapper statusLabelMapper;
    
    @Autowired
    private CustomFieldMapper customFieldMapper;
    

    
    @Autowired
    private AssetSubCategoryMapper assetSubCategoryMapper;
    
    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;

    @Autowired
    private CustomFormRepository customFormRepository;
    
    @Autowired
    private CustomFormDataRepository customFormDataRepository;
    
    @Autowired
    private CustomFormMapper customFormMapper;
    
    @Autowired
    private CustomFormDataMapper customFormDataMapper;
    
    @Autowired
    private MinioService minioService;
    
    @Autowired
    private AssetRepository assetRepository;

    // Category methods
    public List<CategoryGetDTO> getAllCategories(String companyId) {
        List<Category> categories = categoryRepository.findByCompanyIdAndIsActiveTrue(companyId);
        return categories.stream()
            .map(this::mapCategoryToGetDTO)
            .collect(Collectors.toList());
    }

    public CategoryGetDTO getCategoryByCategoryId(String categoryId) {
        // This method is deprecated - use getCategoryByCategoryIdForCompany instead for security
        throw new RuntimeException("This method is deprecated for security reasons. Use getCategoryByCategoryIdForCompany(companyId, categoryId) instead.");
    }
    
    /**
     * Get category by categoryId for a specific company (company-isolated)
     * @param companyId Company ID to validate
     * @param categoryId Category ID
     * @return Category for the specified company
     */
    public CategoryGetDTO getCategoryByCategoryIdForCompany(String companyId, String categoryId) {
        Category category = categoryRepository.findByCategoryIdAndCompanyId(categoryId, companyId)
            .orElseThrow(() -> new RuntimeException("Category not found with categoryId: " + categoryId + " for company: " + companyId));
        return mapCategoryToGetDTO(category);
    }

    public Category createCategory(CategoryDTO categoryDTO, String companyId, String userId) {
        try {
            // Input validation
            if (categoryDTO == null) {
                throw new IllegalArgumentException("CategoryDTO cannot be null");
            }
            if (companyId == null || companyId.trim().isEmpty()) {
                throw new IllegalArgumentException("Company ID cannot be null or empty");
            }
            if (userId == null || userId.trim().isEmpty()) {
                throw new IllegalArgumentException("User ID cannot be null or empty");
            }
            
            System.out.println("Service: Creating category with name: " + categoryDTO.getName());
            
            Category category = categoryMapper.toEntity(categoryDTO);
            if (category == null) {
                throw new RuntimeException("Failed to map CategoryDTO to Category entity");
            }
            
            category.setId(String.valueOf(snowflakeIdGenerator.nextId()));
            category.setCategoryId("CAT-" + snowflakeIdGenerator.nextId());
            category.setCompanyId(companyId);
            category.setCreatedBy(userId);
            category.setUpdatedBy(userId);
            category.setIsActive(true);
            category.setCreatedAt(LocalDateTime.now());
            category.setUpdatedAt(LocalDateTime.now());
            
            // Generate and set category code
            if (categoryDTO.getName() != null) {
                String categoryCode = generateCategoryCode(categoryDTO.getName());
                category.setCategoryCode(categoryCode);
                System.out.println("Generated category code: " + categoryCode);
            }
            

            
            System.out.println("Saving category to database...");
            Category saved = categoryRepository.save(category);
            System.out.println("Category saved successfully with ID: " + saved.getId());
            
            return saved;
        } catch (Exception e) {
            System.err.println("Error in createCategory service: " + e.getMessage());
            throw e;
        }
    }

    public Category updateCategory(String id, CategoryDTO categoryDTO) {
        Category category = categoryRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Category not found"));
        categoryMapper.updateEntityFromDTO(categoryDTO, category);
        
        return categoryRepository.save(category);
    }

    public void updateCategoryByCategoryId(String categoryId, CategoryDTO categoryDTO) {
        // This method is deprecated - use updateCategoryByCategoryIdForCompany instead for security
        throw new RuntimeException("This method is deprecated for security reasons. Use updateCategoryByCategoryIdForCompany(categoryId, categoryDTO, companyId) instead.");
    }
    
    /**
     * Update category by categoryId for a specific company (company-isolated)
     * @param categoryId Category ID
     * @param categoryDTO Category data to update
     * @param companyId Company ID to validate
     */
    public void updateCategoryByCategoryIdForCompany(String categoryId, CategoryDTO categoryDTO, String companyId) {
        Category category = categoryRepository.findByCategoryIdAndCompanyId(categoryId, companyId)
            .orElseThrow(() -> new RuntimeException("Category not found: " + categoryId + " for company: " + companyId));
        
        categoryMapper.updateEntityFromDTO(categoryDTO, category);
        category.setUpdatedAt(LocalDateTime.now());
        
        categoryRepository.save(category);
    }

    public void deleteCategory(String id) {
        // Check if any assets are using this category
        long assetCount = assetRepository.countByCategoryId(id);
        if (assetCount > 0) {
            throw new BadRequestException("Cannot delete category. " + assetCount + " asset(s) are currently using this category. Please reassign or delete these assets first.");
        }
        categoryRepository.deleteById(id);
    }

    public void deleteCategoryByCategoryId(String categoryId) {
        System.out.println("Service: Attempting to delete category with categoryId: " + categoryId);
        
        // Check if any assets are using this category
        long assetCount = assetRepository.countByCategoryId(categoryId);
        System.out.println("Service: Found " + assetCount + " assets using this category");
        
        if (assetCount > 0) {
            throw new BadRequestException("Cannot delete category. " + assetCount + " asset(s) are currently using this category. Please reassign or delete these assets first.");
        }
        
        // Check if category exists before deleting
        Optional<Category> existingCategory = categoryRepository.findByCategoryId(categoryId);
        if (existingCategory.isEmpty()) {
            System.out.println("Service: Category not found in repository");
            throw new RuntimeException("Category not found with categoryId: " + categoryId);
        }
        
        System.out.println("Service: Found category: " + existingCategory.get().getName());
        
        // Delete sub-categories first
        long subCategoryDeletedCount = assetSubCategoryRepository.deleteByCategoryId(categoryId);
        System.out.println("Service: Deleted " + subCategoryDeletedCount + " sub-categories");
        
        // Now delete the category
        long deletedCount = categoryRepository.deleteByCategoryId(categoryId);
        System.out.println("Service: Deleted " + deletedCount + " category records");
        
        if (deletedCount == 0) {
            throw new RuntimeException("Failed to delete category. No records were deleted.");
        }
        
        System.out.println("Service: Category deleted successfully");
    }

    public void updateCategoriesBatch(List<CategoryDTO> categoryDTOs) {
        // This method is deprecated - use updateCategoriesBatchForCompany instead for security
        throw new RuntimeException("This method is deprecated for security reasons. Use updateCategoriesBatchForCompany(companyId, categoryDTOs) instead.");
    }
    
    /**
     * Update categories batch for a specific company (company-isolated)
     * @param companyId Company ID to validate
     * @param categoryDTOs List of category DTOs to update
     */
    public void updateCategoriesBatchForCompany(String companyId, List<CategoryDTO> categoryDTOs) {
        for (CategoryDTO dto : categoryDTOs) {
            Category category = categoryRepository.findByCategoryIdAndCompanyId(dto.getCategoryId(), companyId)
                .orElseThrow(() -> new RuntimeException("Category not found: " + dto.getCategoryId() + " for company: " + companyId));
            categoryMapper.updateEntityFromDTO(dto, category);
            
            categoryRepository.save(category);
        }
    }

    // Location methods
    /**
     * Get all locations for a specific company (company-isolated)
     * @param companyId Company ID to filter locations
     * @return List of locations for the specified company
     */
    public List<LocationGetDTO> getAllLocationsByCompany(String companyId) {
        List<Location> locations = locationRepository.findByCompanyId(companyId);
        return locations.stream()
            .map(this::mapLocationToGetDTO)
            .collect(Collectors.toList());
    }

    /**
     * Get all locations (DEPRECATED - use getAllLocationsByCompany instead for security)
     * @deprecated This method returns ALL locations from ALL companies - security risk
     * @return List of all locations (use with caution)
     */
    @Deprecated
    public List<LocationGetDTO> getAllLocations() {
        List<Location> locations = locationRepository.findAll();
        return locations.stream()
            .map(this::mapLocationToGetDTO)
            .collect(Collectors.toList());
    }

    public LocationGetDTO getLocationByLocationId(String locationId) {
        // This method is deprecated - use getLocationByLocationIdForCompany instead for security
        throw new RuntimeException("This method is deprecated for security reasons. Use getLocationByLocationIdForCompany(companyId, locationId) instead.");
    }

    /**
     * Get location by locationId for a specific company (company-isolated)
     * @param companyId Company ID to filter location
     * @param locationId Location ID
     * @return Location for the specified company
     */
    public LocationGetDTO getLocationByLocationIdForCompany(String companyId, String locationId) {
        Location location = locationRepository.findByLocationIdAndCompanyId(locationId, companyId)
            .orElseThrow(() -> new RuntimeException("Location not found with locationId: " + locationId + " for company: " + companyId));
        return mapLocationToGetDTO(location);
    }

    public Location createLocation(LocationDTO locationDTO) {
        Location location = locationMapper.toEntity(locationDTO);
        location.setId(String.valueOf(snowflakeIdGenerator.nextId()));
        location.setLocationId("LOC-" + snowflakeIdGenerator.nextId());
        
        // Ensure companyId is set from the DTO
        if (locationDTO.getCompanyId() != null) {
            location.setCompanyId(locationDTO.getCompanyId());
        }
        
        return locationRepository.save(location);
    }

    public Location updateLocation(String id, LocationDTO locationDTO) {
        Location location = locationRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Location not found"));
        locationMapper.updateEntityFromDTO(locationDTO, location);
        
        return locationRepository.save(location);
    }

    public void updateLocationByLocationId(String locationId, LocationDTO locationDTO) {
        // This method is deprecated - use updateLocationByLocationIdForCompany instead for security
        throw new RuntimeException("This method is deprecated for security reasons. Use updateLocationByLocationIdForCompany(locationId, locationDTO, companyId) instead.");
    }
    
    /**
     * Update location by locationId for a specific company (company-isolated)
     * @param locationId Location ID
     * @param locationDTO Location data to update
     * @param companyId Company ID to validate
     */
    public void updateLocationByLocationIdForCompany(String locationId, LocationDTO locationDTO, String companyId) {
        Location location = locationRepository.findByLocationIdAndCompanyId(locationId, companyId)
            .orElseThrow(() -> new RuntimeException("Location not found: " + locationId + " for company: " + companyId));
        
        locationMapper.updateEntityFromDTO(locationDTO, location);
        // Note: Location model doesn't have updatedAt field
        
        locationRepository.save(location);
    }

    public void deleteLocation(String id) {
        // Check if any assets are using this location
        long assetCount = assetRepository.countByLocationId(id);
        if (assetCount > 0) {
            throw new BadRequestException("Cannot delete location. " + assetCount + " asset(s) are currently using this location. Please reassign or delete these assets first.");
        }
        
        locationRepository.deleteById(id);
    }

    public void deleteLocationByLocationId(String locationId) {
        // Check if any assets are using this location
        long assetCount = assetRepository.countByLocationId(locationId);
        if (assetCount > 0) {
            throw new BadRequestException("Cannot delete location. " + assetCount + " asset(s) are currently using this location. Please reassign or delete these assets first.");
        }
        
        locationRepository.deleteByLocationId(locationId);
    }

    public void updateLocationsBatch(List<LocationDTO> locationDTOs) {
        // This method is deprecated - use updateLocationsBatchForCompany instead for security
        throw new RuntimeException("This method is deprecated for security reasons. Use updateLocationsBatchForCompany(companyId, locationDTOs) instead.");
    }
    
    /**
     * Update locations batch for a specific company (company-isolated)
     * @param companyId Company ID to validate
     * @param locationDTOs List of location DTOs to update
     */
    public void updateLocationsBatchForCompany(String companyId, List<LocationDTO> locationDTOs) {
        for (LocationDTO dto : locationDTOs) {
            Location location = locationRepository.findByLocationIdAndCompanyId(dto.getLocationId(), companyId)
                .orElseThrow(() -> new RuntimeException("Location not found: " + dto.getLocationId() + " for company: " + companyId));
            locationMapper.updateEntityFromDTO(dto, location);
            
            locationRepository.save(location);
        }
    }

    // Status Label methods
    /**
     * Get all status labels for a specific company (company-isolated)
     * @param companyId Company ID to filter status labels
     * @return List of status labels for the specified company
     */
    public List<StatusLabelGetDTO> getAllStatusLabelsByCompany(String companyId) {
        List<StatusLabel> statusLabels = statusLabelRepository.findByCompanyId(companyId);
        return statusLabels.stream()
            .map(this::mapStatusLabelToGetDTO)
            .collect(Collectors.toList());
    }

    /**
     * Get all status labels (DEPRECATED - use getAllStatusLabelsByCompany instead for security)
     * @deprecated This method returns ALL status labels from ALL companies - security risk
     * @return List of all status labels (use with caution)
     */
    @Deprecated
    public List<StatusLabelGetDTO> getAllStatusLabels() {
        List<StatusLabel> statusLabels = statusLabelRepository.findAll();
        return statusLabels.stream()
            .map(this::mapStatusLabelToGetDTO)
            .collect(Collectors.toList());
    }

    public StatusLabelGetDTO getStatusLabelByStatusLabelId(String statusLabelId) {
        // This method is deprecated - use getStatusLabelByStatusLabelIdForCompany instead for security
        throw new RuntimeException("This method is deprecated for security reasons. Use getStatusLabelByStatusLabelIdForCompany(companyId, statusLabelId) instead.");
    }

    /**
     * Get status label by statusLabelId for a specific company (company-isolated)
     * @param companyId Company ID to filter status label
     * @param statusLabelId Status Label ID
     * @return Status Label for the specified company
     */
    public StatusLabelGetDTO getStatusLabelByStatusLabelIdForCompany(String companyId, String statusLabelId) {
        // Validate the statusLabelId parameter
        if (statusLabelId == null || statusLabelId.trim().isEmpty() || "undefined".equals(statusLabelId)) {
            throw new BadRequestException("Invalid status label ID. Please provide a valid status label ID.");
        }
        
        StatusLabel statusLabel = statusLabelRepository.findByStatusLabelIdAndCompanyId(statusLabelId, companyId)
            .orElseThrow(() -> new RuntimeException("Status Label not found with statusLabelId: " + statusLabelId + " for company: " + companyId));
        return mapStatusLabelToGetDTO(statusLabel);
    }

    public StatusLabel createStatusLabel(StatusLabelDTO statusLabelDTO) {
        StatusLabel statusLabel = statusLabelMapper.toEntity(statusLabelDTO);
        statusLabel.setId(String.valueOf(snowflakeIdGenerator.nextId()));
        statusLabel.setStatusLabelId("STL-" + snowflakeIdGenerator.nextId());
        
        // Ensure companyId is set from the DTO
        if (statusLabelDTO.getCompanyId() != null) {
            statusLabel.setCompanyId(statusLabelDTO.getCompanyId());
        }
        
        // Handle optional fields
        if (statusLabelDTO.getColor() == null) {
            statusLabel.setColor("#6B7280"); // Default color
        }
        if (statusLabelDTO.getDescription() == null) {
            statusLabel.setDescription(null);
        }
        if (statusLabelDTO.getSortOrder() == null) {
            statusLabel.setSortOrder(0);
        }
        
        return statusLabelRepository.save(statusLabel);
    }

    public StatusLabel updateStatusLabel(String id, StatusLabelDTO statusLabelDTO) {
        StatusLabel statusLabel = statusLabelRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Status Label not found"));
        statusLabelMapper.updateEntityFromDTO(statusLabelDTO, statusLabel);
        
        // Handle optional fields
        if (statusLabelDTO.getColor() == null) {
            statusLabel.setColor("#6B7280");
        }
        if (statusLabelDTO.getDescription() == null) {
            statusLabel.setDescription(null);
        }
        if (statusLabelDTO.getSortOrder() == null) {
            statusLabel.setSortOrder(0);
        }
        
        return statusLabelRepository.save(statusLabel);
    }

    public StatusLabel updateStatusLabelByStatusLabelId(String statusLabelId, StatusLabelDTO statusLabelDTO) {
        // Validate the statusLabelId parameter
        if (statusLabelId == null || statusLabelId.trim().isEmpty() || "undefined".equals(statusLabelId)) {
            throw new BadRequestException("Invalid status label ID. Please provide a valid status label ID.");
        }
        
        StatusLabel statusLabel = statusLabelRepository.findByStatusLabelId(statusLabelId)
            .orElseThrow(() -> new RuntimeException("Status Label not found with statusLabelId: " + statusLabelId));
        statusLabelMapper.updateEntityFromDTO(statusLabelDTO, statusLabel);
        
        // Handle optional fields
        if (statusLabelDTO.getColor() == null) {
            statusLabel.setColor("#6B7280");
        }
        if (statusLabelDTO.getDescription() == null) {
            statusLabel.setDescription(null);
        }
        if (statusLabelDTO.getSortOrder() == null) {
            statusLabel.setSortOrder(0);
        }
        
        return statusLabelRepository.save(statusLabel);
    }
    
    /**
     * Update status label by statusLabelId for a specific company (company-isolated)
     * @param statusLabelId Status Label ID
     * @param statusLabelDTO Status Label data to update
     * @param companyId Company ID to validate
     */
    public StatusLabel updateStatusLabelByStatusLabelIdForCompany(String statusLabelId, StatusLabelDTO statusLabelDTO, String companyId) {
        StatusLabel statusLabel = statusLabelRepository.findByStatusLabelIdAndCompanyId(statusLabelId, companyId)
            .orElseThrow(() -> new RuntimeException("Status label not found: " + statusLabelId + " for company: " + companyId));
        
        statusLabelMapper.updateEntityFromDTO(statusLabelDTO, statusLabel);
        statusLabel.setUpdatedAt(LocalDateTime.now());
        
        return statusLabelRepository.save(statusLabel);
    }

    public void deleteStatusLabel(String id) {
        // Check if any assets are using this status label
        long assetCount = assetRepository.countByStatusLabelId(id);
        if (assetCount > 0) {
            throw new BadRequestException("Cannot delete status label. " + assetCount + " asset(s) are currently using this status label. Please reassign or delete these assets first.");
        }
        statusLabelRepository.deleteById(id);
    }

    public boolean deleteStatusLabelByStatusLabelId(String statusLabelId) {
        System.out.println("Service: Attempting to delete status label with ID: " + statusLabelId);
        
        // Validate the statusLabelId parameter
        if (statusLabelId == null || statusLabelId.trim().isEmpty() || "undefined".equals(statusLabelId)) {
            System.out.println("Service: Invalid status label ID provided: " + statusLabelId);
            throw new BadRequestException("Invalid status label ID. Please provide a valid status label ID.");
        }
        
        // Check if any assets are using this status label
        long assetCount = assetRepository.countByStatusLabelId(statusLabelId);
        if (assetCount > 0) {
            System.out.println("Service: Cannot delete status label - " + assetCount + " assets are using it");
            throw new BadRequestException("Cannot delete status label. " + assetCount + " asset(s) are currently using this status label. Please reassign or delete these assets first.");
        }
        
        long deletedCount = statusLabelRepository.deleteByStatusLabelId(statusLabelId);
        System.out.println("Service: Deleted " + deletedCount + " status label(s) with ID: " + statusLabelId);
        return deletedCount > 0;
    }

    public void updateStatusLabelsBatch(List<StatusLabelDTO> statusLabelDTOs) {
        // This method is deprecated - use updateStatusLabelsBatchForCompany instead for security
        throw new RuntimeException("This method is deprecated for security reasons. Use updateStatusLabelsBatchForCompany(companyId, statusLabelDTOs) instead.");
    }
    
    /**
     * Update status labels batch for a specific company (company-isolated)
     * @param companyId Company ID to validate
     * @param statusLabelDTOs List of status label DTOs to update
     */
    public void updateStatusLabelsBatchForCompany(String companyId, List<StatusLabelDTO> statusLabelDTOs) {
        for (StatusLabelDTO dto : statusLabelDTOs) {
            StatusLabel statusLabel = statusLabelRepository.findByStatusLabelIdAndCompanyId(dto.getStatusLabelId(), companyId)
                .orElseThrow(() -> new RuntimeException("Status label not found: " + dto.getStatusLabelId() + " for company: " + companyId));
            statusLabelMapper.updateEntityFromDTO(dto, statusLabel);
            
            // Handle optional fields
            if (dto.getColor() == null) {
                statusLabel.setColor("#6B7280");
            }
            if (dto.getDescription() == null) {
                statusLabel.setDescription(null);
            }
            if (dto.getSortOrder() == null) {
                statusLabel.setSortOrder(0);
            }
            
            statusLabelRepository.save(statusLabel);
        }
    }

    // Custom Field methods
    /**
     * Get all custom fields for a specific company (company-isolated)
     * @param companyId Company ID to filter custom fields
     * @return List of custom fields for the specified company
     */
    public List<CustomField> getAllCustomFieldsByCompany(String companyId) {
        // Custom fields are linked to categories, so filter by company through categories
        List<Category> companyCategories = categoryRepository.findByCompanyId(companyId);
        List<String> companyCategoryIds = companyCategories.stream()
            .map(Category::getCategoryId)
            .collect(Collectors.toList());
        
        return customFieldRepository.findByCategoryIdIn(companyCategoryIds);
    }

    /**
     * Get all custom fields (DEPRECATED - use getAllCustomFieldsByCompany instead for security)
     * @deprecated This method returns ALL custom fields from ALL companies - security risk
     * @return List of all custom fields (use with caution)
     */
    @Deprecated
    public List<CustomField> getAllCustomFields() {
        return customFieldRepository.findAll();
    }
    
    public List<CustomField> getCustomFieldsByCategoryId(String categoryId) {
        return customFieldRepository.findByCategoryId(categoryId);
    }

    public CustomField createCustomField(CustomFieldDTO customFieldDTO) {
        // Validate required fields
        if (customFieldDTO.getCategoryId() == null || customFieldDTO.getCategoryId().isEmpty()) {
            throw new BadRequestException("Category ID is required");
        }
        if (customFieldDTO.getLabel() == null || customFieldDTO.getLabel().trim().isEmpty()) {
            throw new BadRequestException("Field label is required");
        }
        if (customFieldDTO.getType() == null || customFieldDTO.getType().trim().isEmpty()) {
            throw new BadRequestException("Field type is required");
        }
        
        // Validate category exists
        categoryRepository.findByCategoryId(customFieldDTO.getCategoryId())
            .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        
        // Check for duplicate field name in the same category
        if (customFieldRepository.findByCategoryIdAndLabel(customFieldDTO.getCategoryId(), customFieldDTO.getLabel()).isPresent()) {
            throw new BadRequestException("A field with this label already exists in this category");
        }
        
        CustomField customField = customFieldMapper.toEntity(customFieldDTO);
        customField.setId(String.valueOf(snowflakeIdGenerator.nextId()));
        customField.setCreatedAt(LocalDateTime.now());
        customField.setUpdatedAt(LocalDateTime.now());
        customField.setEnabled(true); // Default to enabled
        
        return customFieldRepository.save(customField);
    }

    public CustomField updateCustomField(String id, CustomFieldDTO customFieldDTO) {
        CustomField customField = customFieldRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Custom Field not found"));
        customFieldMapper.updateEntityFromDTO(customFieldDTO, customField);
        return customFieldRepository.save(customField);
    }

    public void updateCustomFieldsBatch(String categoryId, List<CustomFieldDTO> customFieldDTOs) {
        for (CustomFieldDTO dto : customFieldDTOs) {
            if (dto.getId() != null && !dto.getId().isEmpty()) {
                // Update existing field
                CustomField customField = customFieldRepository.findById(dto.getId())
                    .orElseThrow(() -> new RuntimeException("Custom Field not found: " + dto.getId()));
                customFieldMapper.updateEntityFromDTO(dto, customField);
                customFieldRepository.save(customField);
            } else {
                // Create new field
                CustomField customField = customFieldMapper.toEntity(dto);
                customField.setId(String.valueOf(snowflakeIdGenerator.nextId()));
                customField.setCategoryId(categoryId); // Ensure categoryId is set
                customFieldRepository.save(customField);
            }
        }
    }

    public void deleteCustomField(String id) {
        customFieldRepository.deleteById(id);
    }


    
    /**
     * Map Location entity to GET DTO (excludes contact fields)
     */
    private LocationGetDTO mapLocationToGetDTO(Location location) {
        LocationGetDTO dto = new LocationGetDTO();
        dto.setLocationId(location.getLocationId());
        dto.setCompanyId(location.getCompanyId());
        dto.setName(location.getName());
        dto.setIsActive(location.getIsActive());
        dto.setCreatedBy(location.getCreatedBy());
        dto.setUpdatedBy(location.getUpdatedBy());
        return dto;
    }
    
    /**
     * Map StatusLabel entity to GET DTO (excludes color)
     */
    private StatusLabelGetDTO mapStatusLabelToGetDTO(StatusLabel statusLabel) {
        StatusLabelGetDTO dto = new StatusLabelGetDTO();
        dto.setStatusLabelId(statusLabel.getStatusLabelId());
        dto.setCompanyId(statusLabel.getCompanyId());
        dto.setName(statusLabel.getName());
        dto.setColor(statusLabel.getColor());
        dto.setDescription(statusLabel.getDescription());
        dto.setIsSystemDefault(statusLabel.getIsSystemDefault());
        dto.setIsActive(statusLabel.getIsActive());
        dto.setSortOrder(statusLabel.getSortOrder());
        dto.setCreatedBy(statusLabel.getCreatedBy());
        dto.setUpdatedBy(statusLabel.getUpdatedBy());
        return dto;
    }

    public CategoryGetDTO mapCategoryToGetDTO(Category category) {
        CategoryGetDTO dto = new CategoryGetDTO();
        dto.setCategoryId(category.getCategoryId());
        dto.setCompanyId(category.getCompanyId());
        dto.setName(category.getName());
        dto.setCategoryCode(category.getCategoryCode());

        dto.setIsActive(category.getIsActive());
        dto.setCreatedBy(category.getCreatedBy());
        dto.setUpdatedBy(category.getUpdatedBy());
        
        // Get sub-categories for this category
        List<AssetSubCategory> subCategories = assetSubCategoryRepository.findByCategoryIdAndIsActiveTrue(category.getCategoryId());
        List<AssetSubCategoryGetDTO> subCategoryDTOs = subCategories.stream()
            .map(this::mapSubCategoryToGetDTO)
            .collect(Collectors.toList());
        dto.setSubCategories(subCategoryDTOs);
        
        return dto;
    }

    // Sub-Category methods
    public List<AssetSubCategoryGetDTO> getSubCategoriesByCategoryId(String categoryId) {
        List<AssetSubCategory> subCategories = assetSubCategoryRepository.findByCategoryIdAndIsActiveTrue(categoryId);
        return subCategories.stream()
            .map(this::mapSubCategoryToGetDTO)
            .collect(Collectors.toList());
    }

    public AssetSubCategoryGetDTO getSubCategoryBySubCategoryId(String subCategoryId) {
        // This method is deprecated - use getSubCategoryBySubCategoryIdForCompany instead for security
        throw new RuntimeException("This method is deprecated for security reasons. Use getSubCategoryBySubCategoryIdForCompany(companyId, subCategoryId) instead.");
    }
    
    /**
     * Get sub-category by subCategoryId for a specific company (company-isolated)
     * @param companyId Company ID to validate
     * @param subCategoryId Sub-category ID
     * @return Sub-category for the specified company
     */
    public AssetSubCategoryGetDTO getSubCategoryBySubCategoryIdForCompany(String companyId, String subCategoryId) {
        // First find the subcategory
        AssetSubCategory subCategory = assetSubCategoryRepository.findBySubCategoryId(subCategoryId)
            .orElseThrow(() -> new RuntimeException("Sub-category not found with subCategoryId: " + subCategoryId));
        
        // Then validate that the parent category belongs to the company
        Category parentCategory = categoryRepository.findByCategoryIdAndCompanyId(subCategory.getCategoryId(), companyId)
            .orElseThrow(() -> new RuntimeException("Sub-category " + subCategoryId + " does not belong to company " + companyId));
        
        return mapSubCategoryToGetDTO(subCategory);
    }

    public AssetSubCategoryGetDTO createSubCategory(String categoryId, AssetSubCategoryDTO subCategoryDTO, String companyId, String userId) {
        try {
            System.out.println("Creating subcategory for categoryId: " + categoryId + " and companyId: " + companyId);
            
            // First try to find by categoryId (the expected format like CAT-xxx)
            Optional<Category> categoryOpt = categoryRepository.findByCategoryIdAndCompanyId(categoryId, companyId);
            
            // If not found, also try by the internal id field (for backward compatibility)
            if (categoryOpt.isEmpty()) {
                System.out.println("Category not found with categoryId: " + categoryId + ", trying with internal id...");
                categoryOpt = categoryRepository.findByIdAndCompanyId(categoryId, companyId);
            }
            
            Category category = categoryOpt.orElseThrow(() -> {
                // List all categories for debugging
                List<Category> allCategories = categoryRepository.findByCompanyId(companyId);
                System.err.println("Available categories for company " + companyId + ":");
                allCategories.forEach(cat -> 
                    System.err.println("  - ID: " + cat.getId() + ", CategoryID: " + cat.getCategoryId() + ", Name: " + cat.getName())
                );
                return new RuntimeException("Category not found with categoryId: " + categoryId + " for company: " + companyId);
            });
            
            System.out.println("Found category: " + category.getName() + " with ID: " + category.getId() + " and CategoryID: " + category.getCategoryId());
            
            AssetSubCategory subCategory = assetSubCategoryMapper.toEntity(subCategoryDTO);
            subCategory.setId(String.valueOf(snowflakeIdGenerator.nextId()));
            subCategory.setSubCategoryId("SUB-" + snowflakeIdGenerator.nextId());
            subCategory.setCategoryId(category.getCategoryId()); // Use the found category's categoryId
            subCategory.setIsActive(true);
            subCategory.setCreatedAt(LocalDateTime.now());
            subCategory.setUpdatedAt(LocalDateTime.now());
            subCategory.setCreatedBy(userId);
            subCategory.setUpdatedBy(userId);
            
            // Set prefix (arbitrary), code is legacy and ignored by FE now
            if (subCategoryDTO.getPrefix() != null) {
                subCategory.setPrefix(subCategoryDTO.getPrefix());
            }
            
                        // Set suffix
            if (subCategoryDTO.getSuffix() != null) {
                int ns = Math.max(1, Math.min(9999, subCategoryDTO.getSuffix()));
                subCategory.setSuffix(ns);
            } else {
                // default when not provided
                subCategory.setSuffix(1);
            }

            // Initialize suffix to current value or default
            if (subCategory.getSuffix() == null) {
                subCategory.setSuffix(1);
            }
            
            AssetSubCategory saved = assetSubCategoryRepository.save(subCategory);
            System.out.println("Subcategory created successfully with ID: " + saved.getSubCategoryId());
            return mapSubCategoryToGetDTO(saved);
            
        } catch (Exception e) {
            System.err.println("Error creating subcategory: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    public void updateSubCategoryBySubCategoryId(String subCategoryId, AssetSubCategoryDTO subCategoryDTO, String userId) {
        AssetSubCategory subCategory = assetSubCategoryRepository.findBySubCategoryId(subCategoryId)
            .orElseThrow(() -> new RuntimeException("Sub-category not found with subCategoryId: " + subCategoryId));
        
        assetSubCategoryMapper.updateEntityFromDTO(subCategoryDTO, subCategory);
        subCategory.setUpdatedAt(LocalDateTime.now());
        subCategory.setUpdatedBy(userId);  // Set updatedBy field
        
        // Generate sub-category code if name changed
                    // Name updated, no need to generate subCategoryCode anymore
        
        assetSubCategoryRepository.save(subCategory);
    }

    public void updateSubCategoriesBatch(String categoryId, List<AssetSubCategoryDTO> subCategoryDTOs) {
        for (AssetSubCategoryDTO dto : subCategoryDTOs) {
            AssetSubCategory subCategory = assetSubCategoryRepository.findBySubCategoryId(dto.getSubCategoryId())
                .orElseThrow(() -> new RuntimeException("Sub-category not found: " + dto.getSubCategoryId()));
            
            assetSubCategoryMapper.updateEntityFromDTO(dto, subCategory);
            subCategory.setUpdatedAt(LocalDateTime.now());
            
            // Name updated, no need to generate subCategoryCode anymore
            
            assetSubCategoryRepository.save(subCategory);
        }
    }

    public void deleteSubCategoryBySubCategoryId(String subCategoryId) {
        AssetSubCategory subCategory = assetSubCategoryRepository.findBySubCategoryId(subCategoryId)
            .orElseThrow(() -> new RuntimeException("Sub-category not found with subCategoryId: " + subCategoryId));
        
        // Check if any assets are using this sub-category
        long assetCount = assetRepository.countBySubcategoryId(subCategoryId);
        if (assetCount > 0) {
            throw new BadRequestException("Cannot delete sub-category. " + assetCount + " asset(s) are currently using this sub-category. Please reassign or delete these assets first.");
        }
        
        assetSubCategoryRepository.deleteById(subCategory.getId());
    }

    private AssetSubCategoryGetDTO mapSubCategoryToGetDTO(AssetSubCategory subCategory) {
        AssetSubCategoryGetDTO dto = new AssetSubCategoryGetDTO();
        dto.setSubCategoryId(subCategory.getSubCategoryId());
        dto.setCategoryId(subCategory.getCategoryId());
        dto.setName(subCategory.getName());
        dto.setPrefix(subCategory.getPrefix());
        dto.setSuffix(subCategory.getSuffix());
        dto.setIsActive(subCategory.getIsActive());
        dto.setCreatedBy(subCategory.getCreatedBy());
        dto.setUpdatedBy(subCategory.getUpdatedBy());
        return dto;
    }



    private String generateCategoryCode(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "CAT";
        }
        String cleaned = name.replaceAll("[^a-zA-Z]", "").toUpperCase();
        return cleaned.length() >= 3 ? cleaned.substring(0, 3) : cleaned;
    }
    

} 