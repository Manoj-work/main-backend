package com.medhir.rest.repository.settings;

import com.medhir.rest.model.settings.CompanyPayrollSettingsModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CompanyPayrollSettingsRepository extends MongoRepository<CompanyPayrollSettingsModel, String> {
    
    Optional<CompanyPayrollSettingsModel> findByCompanyIdAndIsActiveTrue(String companyId);
    
    Optional<CompanyPayrollSettingsModel> findBySettingsId(String settingsId);
    
    Optional<CompanyPayrollSettingsModel> findByCompanyIdAndSettingsId(String companyId, String settingsId);
    
    boolean existsByCompanyIdAndSettingsId(String companyId, String settingsId);
} 