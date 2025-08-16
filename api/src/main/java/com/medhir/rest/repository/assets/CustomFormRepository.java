package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.CustomForm;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CustomFormRepository extends MongoRepository<CustomForm, String> {
    List<CustomForm> findByCompanyId(String companyId);
    List<CustomForm> findByCompanyIdAndAssignedCategoryId(String companyId, String categoryId);
    List<CustomForm> findByCompanyIdAndIsActiveTrue(String companyId);
    Optional<CustomForm> findByCompanyIdAndName(String companyId, String name);
    void deleteByCompanyId(String companyId);
    
    // Add this missing method
    List<CustomForm> findByAssignedCategoryId(String categoryId);
    
    // Add method to find by formId (not MongoDB _id)
    Optional<CustomForm> findByFormId(String formId);
    
    // Add method to find by formId and companyId for security
    Optional<CustomForm> findByFormIdAndCompanyId(String formId, String companyId);
    
    // Add method to delete by formId
    void deleteByFormId(String formId);
} 