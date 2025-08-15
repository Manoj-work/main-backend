package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.Asset;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface AssetRepository extends MongoRepository<Asset, String> {
    Optional<Asset> findByAssetId(String assetId);
    Optional<Asset> findByCompanyIdAndAssetId(String companyId, String assetId);
    boolean existsByCompanyIdAndAssetId(String companyId, String assetId);
    long countByCategoryId(String categoryId);
    List<Asset> findByCategoryId(String categoryId);
    Optional<Asset> findTopByCompanyIdAndAssetIdStartingWithOrderByAssetIdDesc(String companyId, String assetIdPrefix);
    Optional<Asset> findTopByCompanyIdAndCategoryIdAndAssetIdStartingWithOrderByAssetIdDesc(String companyId, String categoryId, String assetIdPrefix);
    Optional<Asset> findTopByCompanyIdAndSubcategoryIdAndAssetIdStartingWithOrderByAssetIdDesc(String companyId, String subcategoryId, String assetIdPrefix);
    
    // Methods to check for assets using status labels and categories
    long countByStatusLabelId(String statusLabelId);
    List<Asset> findByStatusLabelId(String statusLabelId);
    
    // Method to check for assets using a specific category
    long countByCategoryIdAndStatusLabelId(String categoryId, String statusLabelId);
    
    // Method to get assets by company ID
    List<Asset> findByCompanyId(String companyId);
    
    // Method to count assets by location ID
    long countByLocationId(String locationId);
    
    // Method to count assets by subcategory ID
    long countBySubcategoryId(String subCategoryId);
} 