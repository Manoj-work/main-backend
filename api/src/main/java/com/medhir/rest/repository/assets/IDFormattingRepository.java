package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.IDFormatting;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IDFormattingRepository extends MongoRepository<IDFormatting, String> {
    
    Optional<IDFormatting> findByCategoryId(String categoryId);
    
    Optional<IDFormatting> findByCategoryIdAndCompanyId(String categoryId, String companyId);
    
    Optional<IDFormatting> findByFormattingRuleId(String formattingRuleId);
    
    List<IDFormatting> findByCompanyId(String companyId);
    
    List<IDFormatting> findByCompanyIdAndIsActiveTrue(String companyId);
    
    boolean existsByCompanyIdAndCategoryId(String companyId, String categoryId);
    
    void deleteByCategoryId(String categoryId);
    
    void deleteByFormattingRuleId(String formattingRuleId);
    
    long deleteByCompanyIdAndCategoryId(String companyId, String categoryId);
} 