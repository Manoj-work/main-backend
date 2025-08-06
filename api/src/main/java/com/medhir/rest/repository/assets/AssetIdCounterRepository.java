package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.AssetIdCounter;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AssetIdCounterRepository extends MongoRepository<AssetIdCounter, String> {
    
    Optional<AssetIdCounter> findByCategoryIdAndSubCategoryId(String categoryId, String subCategoryId);
    
    Optional<AssetIdCounter> findByCategoryId(String categoryId);
    
    Optional<AssetIdCounter> findByCounterId(String counterId);
} 