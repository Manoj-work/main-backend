package com.medhir.rest.repository.settings;

import com.medhir.rest.model.settings.CompanyPayrollSettingsModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyPayrollSettingsRepository extends MongoRepository<CompanyPayrollSettingsModel, String> {
    
    Optional<CompanyPayrollSettingsModel> findByCompanyId(String companyId);
    
    List<CompanyPayrollSettingsModel> findAllByCompanyId(String companyId);
    
    Optional<CompanyPayrollSettingsModel> findBySettingsId(String settingsId);
    
    boolean existsByCompanyId(String companyId);
} 