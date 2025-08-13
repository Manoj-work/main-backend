package com.medhir.rest.service.assets;

import com.medhir.rest.model.assets.Category;
import com.medhir.rest.model.assets.Category.AssetSubCategory;
import com.medhir.rest.repository.assets.CategoryRepository;
import com.medhir.rest.repository.assets.AssetSubCategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AssetIdGeneratorService {
    
    @Autowired
    private CategoryRepository categoryRepository;
    
    @Autowired
    private AssetSubCategoryRepository assetSubCategoryRepository;
    
    /**
     * Generates the next asset ID for a given category and optional sub-category
     * @param categoryId The category ID to generate asset ID for
     * @param subCategoryId Optional sub-category ID
     * @return The generated asset ID (e.g., "ITE-LAP-001")
     */
    public String generateAssetId(String categoryId, String subCategoryId) {
        if (subCategoryId != null) {
            return generateAssetIdWithSubcategory(categoryId, subCategoryId);
        } else {
            return generateAssetIdForCategory(categoryId);
        }
    }
    
    /**
     * Generates asset ID for category only (no sub-category)
     */
    public String generateAssetId(String categoryId) {
        return generateAssetIdForCategory(categoryId);
    }
    
    /**
     * Generate asset ID with subcategory
     */
    private String generateAssetIdWithSubcategory(String categoryId, String subCategoryId) {
        Optional<AssetSubCategory> subCategoryOpt = assetSubCategoryRepository.findBySubCategoryId(subCategoryId);
        if (subCategoryOpt.isEmpty()) {
            throw new RuntimeException("Sub-category not found: " + subCategoryId);
        }
        
        AssetSubCategory subCategory = subCategoryOpt.get();
        String prefix = subCategory.getPrefix() != null ? subCategory.getPrefix() : "ASSET";
        
        // Use the suffix from the subcategory
        int nextNumber = subCategory.getSuffix() != null ? subCategory.getSuffix() : 1;
        
        // Generate the asset ID
        String assetId = String.format("%s-%04d", prefix, nextNumber);
        
        // Update the suffix for next time
        subCategory.setSuffix(nextNumber + 1);
        assetSubCategoryRepository.save(subCategory);
        
        return assetId;
    }
    
    /**
     * Generate asset ID for category only
     */
    private String generateAssetIdForCategory(String categoryId) {
        Optional<Category> categoryOpt = categoryRepository.findByCategoryId(categoryId);
        if (categoryOpt.isEmpty()) {
            throw new RuntimeException("Category not found: " + categoryId);
        }
        
        Category category = categoryOpt.get();
        String categoryCode = category.getCategoryCode() != null ? category.getCategoryCode() : "ASSET";
        
        // For category-only asset IDs, use a simple counter
        // This is a simplified approach since we removed the complex counter system
        return String.format("%s-%04d", categoryCode, 1);
    }
} 