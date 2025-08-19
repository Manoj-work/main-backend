package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.Category;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends MongoRepository<Category, String> {
    
    Optional<Category> findByCategoryId(String categoryId);
    
    Optional<Category> findByCategoryIdAndCompanyId(String categoryId, String companyId);
    
    Optional<Category> findByIdAndCompanyId(String id, String companyId);
    
    List<Category> findByCompanyIdAndIsActiveTrue(String companyId);
    
    List<Category> findByCompanyId(String companyId);
    
    boolean existsByCompanyIdAndName(String companyId, String name);
    
    boolean existsByCompanyIdAndCategoryCode(String companyId, String categoryCode);
    
    long deleteByCategoryId(String categoryId);
    
    long deleteByCompanyIdAndCategoryId(String companyId, String categoryId);
} 