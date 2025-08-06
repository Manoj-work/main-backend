package com.medhir.rest.service.assets;

import com.medhir.rest.model.assets.Category;
import com.medhir.rest.model.assets.Category.AssetSubCategory;
import com.medhir.rest.repository.assets.CategoryRepository;
import com.medhir.rest.repository.assets.AssetSubCategoryRepository;
import com.medhir.rest.repository.assets.AssetRepository;
import com.medhir.rest.dto.assets.CategoryDTO;
import com.medhir.rest.dto.assets.CategoryGetDTO;
import com.medhir.rest.dto.assets.AssetSubCategoryDTO;
import com.medhir.rest.dto.assets.AssetSubCategoryGetDTO;
import com.medhir.rest.exception.BadRequestException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AssetCategoryService {
    
    @Autowired
    private CategoryRepository categoryRepository;
    
    @Autowired
    private AssetSubCategoryRepository subCategoryRepository;
    
    @Autowired
    private AssetRepository assetRepository;
    
    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;
    
    /**
     * Get all categories with sub-categories for a company
     */
    public List<CategoryGetDTO> getAllCategoriesWithSubCategories(String companyId) {
        List<Category> categories = categoryRepository.findByCompanyIdAndIsActiveTrue(companyId);
        
        return categories.stream().map(category -> {
            CategoryGetDTO dto = mapCategoryToGetDTO(category);
            
            // Get sub-categories
            List<AssetSubCategory> subCategories = subCategoryRepository.findByCategoryIdAndIsActiveTrue(category.getCategoryId());
            dto.setSubCategories(subCategories.stream()
                .map(this::mapSubCategoryToGetDTO)
                .collect(Collectors.toList()));
            
            return dto;
        }).collect(Collectors.toList());
    }
    
    /**
     * Get category by ID with company validation
     */
    public CategoryGetDTO getCategoryById(String categoryId, String companyId) {
        Category category = categoryRepository.findByCategoryIdAndCompanyId(categoryId, companyId)
            .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));
        
        CategoryGetDTO dto = mapCategoryToGetDTO(category);
        
        // Include sub-categories
        List<AssetSubCategory> subCategories = subCategoryRepository.findByCategoryIdAndIsActiveTrue(categoryId);
        dto.setSubCategories(subCategories.stream()
            .map(this::mapSubCategoryToGetDTO)
            .collect(Collectors.toList()));
        
        return dto;
    }
    
    /**
     * Create a new category
     */
    @Transactional
    public CategoryDTO createCategory(CategoryDTO categoryDTO, String companyId, String userId) {
        // Validate unique name per company
        if (categoryRepository.existsByCompanyIdAndName(companyId, categoryDTO.getName())) {
            throw new BadRequestException("Category name already exists in this company");
        }
        
        // Validate category code uniqueness
        String categoryCode = generateCategoryCode(categoryDTO.getName());
        if (categoryRepository.existsByCompanyIdAndCategoryCode(companyId, categoryCode)) {
            throw new BadRequestException("Category code already exists in this company");
        }
        
        Category category = new Category();
        category.setCategoryId("CAT-" + snowflakeIdGenerator.nextId());
        category.setCompanyId(companyId);
        category.setName(categoryDTO.getName());
        category.setCategoryCode(categoryCode);
        category.setIsActive(true);
        category.setCreatedAt(LocalDateTime.now());
        category.setUpdatedAt(LocalDateTime.now());
        category.setCreatedBy(userId);
        
        Category saved = categoryRepository.save(category);
        return mapCategoryToDTO(saved);
    }
    
    /**
     * Update category
     */
    @Transactional
    public CategoryDTO updateCategory(String categoryId, CategoryDTO categoryDTO, String companyId, String userId) {
        Category category = categoryRepository.findByCategoryIdAndCompanyId(categoryId, companyId)
            .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        
        // Validate unique name if changed
        if (!category.getName().equals(categoryDTO.getName())) {
            if (categoryRepository.existsByCompanyIdAndName(companyId, categoryDTO.getName())) {
                throw new BadRequestException("Category name already exists in this company");
            }
        }
        
        // Update fields
        category.setName(categoryDTO.getName());
        category.setUpdatedAt(LocalDateTime.now());
        category.setUpdatedBy(userId);
        
        // Update category code if name changed
        if (!category.getName().equals(categoryDTO.getName())) {
            category.setCategoryCode(generateCategoryCode(categoryDTO.getName()));
        }
        
        Category saved = categoryRepository.save(category);
        return mapCategoryToDTO(saved);
    }
    
    /**
     * Delete category with validation
     */
    @Transactional
    public void deleteCategory(String categoryId, String companyId) {
        Category category = categoryRepository.findByCategoryIdAndCompanyId(categoryId, companyId)
            .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        
        // Check if sub-categories exist
        long subCategoryCount = subCategoryRepository.countByCategoryIdAndIsActiveTrue(categoryId);
        if (subCategoryCount > 0) {
            throw new BadRequestException("Cannot delete category with existing sub-categories");
        }
        
        // Check if assets exist
        long assetCount = assetRepository.countByCategoryId(categoryId);
        if (assetCount > 0) {
            throw new BadRequestException("Cannot delete category with existing assets");
        }
        
        // Soft delete
        category.setIsActive(false);
        category.setUpdatedAt(LocalDateTime.now());
        categoryRepository.save(category);
    }
    
    /**
     * Create sub-category
     */
    @Transactional
    public AssetSubCategoryDTO createSubCategory(String categoryId, AssetSubCategoryDTO subCategoryDTO, String companyId, String userId) {
        // Validate parent category exists and belongs to company
        Category parentCategory = categoryRepository.findByCategoryIdAndCompanyId(categoryId, companyId)
            .orElseThrow(() -> new ResourceNotFoundException("Parent category not found"));
        
        // Validate unique name within category
        if (subCategoryRepository.existsByCategoryIdAndName(categoryId, subCategoryDTO.getName())) {
            throw new BadRequestException("Sub-category name already exists in this category");
        }
        
        AssetSubCategory subCategory = new AssetSubCategory();
        subCategory.setSubCategoryId("SUB-" + snowflakeIdGenerator.nextId());
        subCategory.setCategoryId(categoryId);
        subCategory.setName(subCategoryDTO.getName());
        subCategory.setDescription(subCategoryDTO.getDescription()); // Can be null
        subCategory.setSubCategoryCode(generateCategoryCode(subCategoryDTO.getName()));
        subCategory.setIsActive(true);
        subCategory.setCreatedAt(LocalDateTime.now());
        subCategory.setUpdatedAt(LocalDateTime.now());
        subCategory.setCreatedBy(userId);
        
        AssetSubCategory saved = subCategoryRepository.save(subCategory);
        return mapSubCategoryToDTO(saved);
    }
    
    /**
     * Update sub-category
     */
    @Transactional
    public AssetSubCategoryDTO updateSubCategory(String subCategoryId, AssetSubCategoryDTO subCategoryDTO, String companyId, String userId) {
        AssetSubCategory subCategory = subCategoryRepository.findBySubCategoryId(subCategoryId)
            .orElseThrow(() -> new ResourceNotFoundException("Sub-category not found"));
        
        // Validate parent category belongs to company
        categoryRepository.findByCategoryIdAndCompanyId(subCategory.getCategoryId(), companyId)
            .orElseThrow(() -> new ResourceNotFoundException("Parent category not found for this company"));
        
        // Validate unique name if changed
        if (!subCategory.getName().equals(subCategoryDTO.getName())) {
            if (subCategoryRepository.existsByCategoryIdAndName(subCategory.getCategoryId(), subCategoryDTO.getName())) {
                throw new BadRequestException("Sub-category name already exists in this category");
            }
        }
        
        // Update fields
        subCategory.setName(subCategoryDTO.getName());
        subCategory.setDescription(subCategoryDTO.getDescription()); // Can be null
        subCategory.setUpdatedAt(LocalDateTime.now());
        subCategory.setUpdatedBy(userId);
        
        // Update code if name changed
        if (!subCategory.getName().equals(subCategoryDTO.getName())) {
            subCategory.setSubCategoryCode(generateCategoryCode(subCategoryDTO.getName()));
        }
        
        AssetSubCategory saved = subCategoryRepository.save(subCategory);
        return mapSubCategoryToDTO(saved);
    }
    
    /**
     * Delete sub-category with validation
     */
    @Transactional
    public void deleteSubCategory(String subCategoryId, String companyId) {
        AssetSubCategory subCategory = subCategoryRepository.findBySubCategoryId(subCategoryId)
            .orElseThrow(() -> new ResourceNotFoundException("Sub-category not found"));
        
        // Validate parent category belongs to company
        categoryRepository.findByCategoryIdAndCompanyId(subCategory.getCategoryId(), companyId)
            .orElseThrow(() -> new ResourceNotFoundException("Parent category not found for this company"));
        
        // Soft delete
        subCategory.setIsActive(false);
        subCategory.setUpdatedAt(LocalDateTime.now());
        subCategoryRepository.save(subCategory);
    }
    
    /**
     * Get sub-categories for a category
     */
    public List<AssetSubCategoryGetDTO> getSubCategoriesByCategory(String categoryId, String companyId) {
        // Validate parent category belongs to company
        categoryRepository.findByCategoryIdAndCompanyId(categoryId, companyId)
            .orElseThrow(() -> new ResourceNotFoundException("Category not found for this company"));
        
        List<AssetSubCategory> subCategories = subCategoryRepository.findByCategoryIdAndIsActiveTrue(categoryId);
        return subCategories.stream()
            .map(this::mapSubCategoryToGetDTO)
            .collect(Collectors.toList());
    }
    
    /**
     * Generate category/sub-category code from name
     */
    private String generateCategoryCode(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "CAT";
        }
        String cleaned = name.replaceAll("[^a-zA-Z]", "").toUpperCase();
        return cleaned.length() >= 3 ? cleaned.substring(0, 3) : cleaned;
    }
    
    /**
     * Map Category entity to DTO (for POST responses)
     */
    private CategoryDTO mapCategoryToDTO(Category category) {
        CategoryDTO dto = new CategoryDTO();
        dto.setId(category.getId());
        dto.setCategoryId(category.getCategoryId());
        dto.setCompanyId(category.getCompanyId());
        dto.setName(category.getName());
        dto.setCategoryCode(category.getCategoryCode());

        dto.setIsActive(category.getIsActive());
        dto.setCreatedBy(category.getCreatedBy());
        dto.setUpdatedBy(category.getUpdatedBy());
        return dto;
    }
    
    /**
     * Map Category entity to GET DTO (excludes description and depreciationRate)
     */
    private CategoryGetDTO mapCategoryToGetDTO(Category category) {
        CategoryGetDTO dto = new CategoryGetDTO();
        dto.setCategoryId(category.getCategoryId());
        dto.setCompanyId(category.getCompanyId());
        dto.setName(category.getName());
        dto.setCategoryCode(category.getCategoryCode());
        dto.setIsActive(category.getIsActive());
        dto.setCreatedBy(category.getCreatedBy());
        dto.setUpdatedBy(category.getUpdatedBy());
        return dto;
    }
    
    /**
     * Map AssetSubCategory entity to DTO (for POST responses)
     */
    private AssetSubCategoryDTO mapSubCategoryToDTO(AssetSubCategory subCategory) {
        AssetSubCategoryDTO dto = new AssetSubCategoryDTO();
        dto.setId(subCategory.getId());
        dto.setSubCategoryId(subCategory.getSubCategoryId());
        dto.setCategoryId(subCategory.getCategoryId());
        dto.setName(subCategory.getName());
        dto.setSubCategoryCode(subCategory.getSubCategoryCode());
        dto.setDescription(subCategory.getDescription());
        dto.setIsActive(subCategory.getIsActive());
        dto.setCreatedBy(subCategory.getCreatedBy());
        dto.setUpdatedBy(subCategory.getUpdatedBy());
        return dto;
    }
    
    /**
     * Map AssetSubCategory entity to GET DTO (excludes description)
     */
    private AssetSubCategoryGetDTO mapSubCategoryToGetDTO(AssetSubCategory subCategory) {
        AssetSubCategoryGetDTO dto = new AssetSubCategoryGetDTO();
        dto.setSubCategoryId(subCategory.getSubCategoryId());
        dto.setCategoryId(subCategory.getCategoryId());
        dto.setName(subCategory.getName());
        dto.setSubCategoryCode(subCategory.getSubCategoryCode());
        dto.setIsActive(subCategory.getIsActive());
        dto.setCreatedBy(subCategory.getCreatedBy());
        dto.setUpdatedBy(subCategory.getUpdatedBy());
        return dto;
    }
} 