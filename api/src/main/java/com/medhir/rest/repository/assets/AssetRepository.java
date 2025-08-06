package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.Asset;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface AssetRepository extends MongoRepository<Asset, String> {
    Optional<Asset> findByAssetId(String assetId);
    long countByCategoryId(String categoryId);
    List<Asset> findByCategoryId(String categoryId);
    
    // Methods to check for assets using status labels and categories
    long countByStatusLabelId(String statusLabelId);
    List<Asset> findByStatusLabelId(String statusLabelId);
    
    // Method to check for assets using a specific category
    long countByCategoryIdAndStatusLabelId(String categoryId, String statusLabelId);
} 