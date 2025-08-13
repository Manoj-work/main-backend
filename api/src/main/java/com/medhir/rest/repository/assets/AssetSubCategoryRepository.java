package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.Category.AssetSubCategory;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssetSubCategoryRepository extends MongoRepository<AssetSubCategory, String> {
    
    Optional<AssetSubCategory> findBySubCategoryId(String subCategoryId);
    
    List<AssetSubCategory> findByCategoryId(String categoryId);
    
    List<AssetSubCategory> findByCategoryIdAndIsActiveTrue(String categoryId);
    
    long countByCategoryIdAndIsActiveTrue(String categoryId);
    
    boolean existsByCategoryIdAndName(String categoryId, String name);
    
    long deleteBySubCategoryId(String subCategoryId);
    
    long deleteByCategoryId(String categoryId);
    

} 