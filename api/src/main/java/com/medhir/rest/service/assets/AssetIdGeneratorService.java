package com.medhir.rest.service.assets;

import com.medhir.rest.model.assets.IDFormatting;
import com.medhir.rest.model.assets.AssetIdCounter;
import com.medhir.rest.model.assets.Category;
import com.medhir.rest.model.assets.Category.AssetSubCategory;
import com.medhir.rest.repository.assets.IDFormattingRepository;
import com.medhir.rest.repository.assets.AssetIdCounterRepository;
import com.medhir.rest.repository.assets.CategoryRepository;
import com.medhir.rest.repository.assets.AssetSubCategoryRepository;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class AssetIdGeneratorService {
    
    @Autowired
    private IDFormattingRepository idFormattingRepository;
    
    @Autowired
    private AssetIdCounterRepository assetIdCounterRepository;
    
    @Autowired
    private CategoryRepository categoryRepository;
    
    @Autowired
    private AssetSubCategoryRepository assetSubCategoryRepository;
    
    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;
    
    /**
     * Generates the next asset ID for a given category and optional sub-category
     * @param categoryId The category ID to generate asset ID for
     * @param subCategoryId Optional sub-category ID
     * @return The generated asset ID (e.g., "ITE-LAP-001")
     */
    @Transactional
    public synchronized String generateAssetId(String categoryId, String subCategoryId) {
        // Get formatting rules
        Optional<IDFormatting> formatOptional = idFormattingRepository.findByCategoryId(categoryId);
        
        if (formatOptional.isEmpty()) {
            // Create default formatting if none exists
            IDFormatting defaultFormat = createDefaultFormatting(categoryId);
            idFormattingRepository.save(defaultFormat);
            return buildAssetId(defaultFormat, categoryId, subCategoryId);
        }
        
        IDFormatting format = formatOptional.get();
        return buildAssetId(format, categoryId, subCategoryId);
    }
    
    /**
     * Generates asset ID for category only (no sub-category)
     */
    @Transactional
    public synchronized String generateAssetId(String categoryId) {
        return generateAssetId(categoryId, null);
    }
    
    /**
     * Builds the asset ID string based on the formatting rules and increments counter
     */
    private String buildAssetId(IDFormatting format, String categoryId, String subCategoryId) {
        // Get or create counter
        AssetIdCounter counter = getOrCreateCounter(categoryId, subCategoryId, format.getStartNumber());
        
        // Build the asset ID using the pattern
        String assetId = buildAssetIdFromPattern(format, categoryId, subCategoryId, counter.getCurrentNumber());
        
        // Update counter
        counter.setCurrentNumber(counter.getCurrentNumber() + 1);
        counter.setLastGeneratedId(assetId);
        counter.setLastGeneratedAt(LocalDateTime.now());
        assetIdCounterRepository.save(counter);
        
        return assetId;
    }
    
    /**
     * Builds asset ID from pattern template
     */
    private String buildAssetIdFromPattern(IDFormatting format, String categoryId, String subCategoryId, Integer currentNumber) {
        String pattern = format.getFormatPattern();
        
        if (pattern == null || pattern.trim().isEmpty()) {
            // Fallback to legacy format
            return buildLegacyAssetId(format, currentNumber);
        }
        
        // Get category information
        Category category = categoryRepository.findByCategoryId(categoryId).orElse(null);
        AssetSubCategory subCategory = null;
        if (subCategoryId != null) {
            subCategory = assetSubCategoryRepository.findBySubCategoryId(subCategoryId).orElse(null);
        }
        
        // Replace placeholders in pattern
        String result = pattern;
        
        // Category placeholders
        if (category != null) {
            result = result.replace("{CATEGORY_CODE}", category.getCategoryCode() != null ? category.getCategoryCode() : "CAT");
            result = result.replace("{CATEGORY_NAME}", category.getName() != null ? category.getName().toUpperCase() : "CATEGORY");
        } else {
            result = result.replace("{CATEGORY_CODE}", format.getCategoryCode() != null ? format.getCategoryCode() : "CAT");
            result = result.replace("{CATEGORY_NAME}", "CATEGORY");
        }
        
        // Sub-category placeholders
        if (subCategory != null) {
            result = result.replace("{SUB_CATEGORY_CODE}", subCategory.getSubCategoryCode() != null ? subCategory.getSubCategoryCode() : "SUB");
            result = result.replace("{SUB_CATEGORY_NAME}", subCategory.getName() != null ? subCategory.getName().toUpperCase() : "SUBCATEGORY");
        } else {
            result = result.replace("{SUB_CATEGORY_CODE}", format.getSubCategoryCode() != null ? format.getSubCategoryCode() : "");
            result = result.replace("{SUB_CATEGORY_NAME}", "");
        }
        
        // Number placeholder
        Integer padding = format.getNumberPadding() != null ? format.getNumberPadding() : 3;
        String formattedNumber = String.format("%0" + padding + "d", currentNumber);
        result = result.replace("{NUMBER}", formattedNumber);
        
        // Clean up any double separators
        String separator = format.getSeparator() != null ? format.getSeparator() : "-";
        result = result.replaceAll(separator + "+", separator);
        
        // Remove leading/trailing separators
        if (result.startsWith(separator)) {
            result = result.substring(separator.length());
        }
        if (result.endsWith(separator)) {
            result = result.substring(0, result.length() - separator.length());
        }
        
        return result;
    }
    
    /**
     * Legacy asset ID building for backward compatibility
     */
    private String buildLegacyAssetId(IDFormatting format, Integer currentNumber) {
        String prefix = format.getPrefix() != null ? format.getPrefix() : "ASSET";
        String objectId = format.getObjectId() != null ? format.getObjectId() : "01";
        
        // Format the number with leading zeros (e.g., 0001)
        String formattedNumber = String.format("%04d", currentNumber);
        
        // Build the asset ID: PREFIX-OBJECTID-NUMBER
        return prefix + "-" + objectId + "-" + formattedNumber;
    }
    
    /**
     * Gets or creates a counter for the given category/sub-category combination
     */
    private AssetIdCounter getOrCreateCounter(String categoryId, String subCategoryId, Integer startNumber) {
        Optional<AssetIdCounter> counterOpt = assetIdCounterRepository.findByCategoryIdAndSubCategoryId(categoryId, subCategoryId);
        
        if (counterOpt.isPresent()) {
            return counterOpt.get();
        }
        
        // Create new counter
        AssetIdCounter counter = new AssetIdCounter(categoryId, subCategoryId, startNumber);
        counter.setCounterId("CNT-" + snowflakeIdGenerator.nextId());
        return assetIdCounterRepository.save(counter);
    }
    
    /**
     * Creates default formatting for a category
     */
    private IDFormatting createDefaultFormatting(String categoryId) {
        Category category = categoryRepository.findByCategoryId(categoryId).orElse(null);
        
        IDFormatting defaultFormat = new IDFormatting();
        defaultFormat.setFormattingRuleId("IDF-" + snowflakeIdGenerator.nextId());
        defaultFormat.setCategoryId(categoryId);
        
        if (category != null) {
            defaultFormat.setCompanyId(category.getCompanyId());
            defaultFormat.setCategoryCode(category.getCategoryCode());
            // New default: include sub-category code with 4-digit number
            defaultFormat.setFormatPattern("{CATEGORY_CODE}-{SUB_CATEGORY_CODE}-{NUMBER}");
        } else {
            defaultFormat.setCategoryCode("ASSET");
            defaultFormat.setFormatPattern("ASSET-XXX-{NUMBER}");
        }
        
        defaultFormat.setStartNumber(1);
        defaultFormat.setNumberPadding(4);
        defaultFormat.setSeparator("-");
        defaultFormat.setIsActive(true);
        
        // Legacy fields for backward compatibility
        defaultFormat.setPrefix(defaultFormat.getCategoryCode());
        defaultFormat.setObjectId("01");
        defaultFormat.setCurrentNumber(1);
        
        return defaultFormat;
    }
    
    /**
     * Preview what the next asset ID would be for a category without generating it
     * @param categoryId The category ID to preview
     * @param subCategoryId Optional sub-category ID
     * @return The next asset ID that would be generated
     */
    public String previewNextAssetId(String categoryId, String subCategoryId) {
        Optional<IDFormatting> formatOptional = idFormattingRepository.findByCategoryId(categoryId);
        
        if (formatOptional.isEmpty()) {
            // Return what would be the default
            if (subCategoryId != null) {
                return "ASSET-SUB-001";
            }
            return "ASSET-001";
        }
        
        IDFormatting format = formatOptional.get();
        
        // Get current counter value without incrementing
        AssetIdCounter counter = getOrCreateCounter(categoryId, subCategoryId, format.getStartNumber());
        
        return buildAssetIdFromPattern(format, categoryId, subCategoryId, counter.getCurrentNumber());
    }

    /**
     * Align the underlying counter to be at least lastSuffix + 1, so that future previews show next value.
     */
    public void alignCounterToSuffix(String categoryId, String subCategoryId, int lastSuffix) {
        Optional<IDFormatting> formatOptional = idFormattingRepository.findByCategoryId(categoryId);
        int start = formatOptional.map(IDFormatting::getStartNumber).orElse(1);
        AssetIdCounter counter = getOrCreateCounter(categoryId, subCategoryId, start);
        int desiredNext = lastSuffix + 1;
        if (counter.getCurrentNumber() < desiredNext) {
            counter.setCurrentNumber(desiredNext);
            assetIdCounterRepository.save(counter);
        }
    }
    
    /**
     * Preview for category only (backward compatibility)
     */
    public String previewNextAssetId(String categoryId) {
        return previewNextAssetId(categoryId, null);
    }
    
    /**
     * Reset counter for a category/sub-category combination
     */
    @Transactional
    public void resetCounter(String categoryId, String subCategoryId, Integer newStartNumber) {
        Optional<AssetIdCounter> counterOpt = assetIdCounterRepository.findByCategoryIdAndSubCategoryId(categoryId, subCategoryId);
        
        if (counterOpt.isPresent()) {
            AssetIdCounter counter = counterOpt.get();
            counter.setCurrentNumber(newStartNumber != null ? newStartNumber : 1);
            counter.setLastGeneratedAt(LocalDateTime.now());
            assetIdCounterRepository.save(counter);
        }
    }
    
    /**
     * Get current counter value for a category/sub-category combination
     */
    public Integer getCurrentCounterValue(String categoryId, String subCategoryId) {
        Optional<AssetIdCounter> counterOpt = assetIdCounterRepository.findByCategoryIdAndSubCategoryId(categoryId, subCategoryId);
        return counterOpt.map(AssetIdCounter::getCurrentNumber).orElse(1);
    }
} 