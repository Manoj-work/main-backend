package com.medhir.rest.service.settings;

import com.medhir.rest.dto.settings.CompanyPayrollSettingsDTO;
import com.medhir.rest.model.settings.CompanyPayrollSettingsModel;

import java.util.List;
import java.util.Optional;

public interface CompanyPayrollSettingsService {
    
    CompanyPayrollSettingsModel createSettings(CompanyPayrollSettingsDTO settingsDTO);
    
    CompanyPayrollSettingsModel updateSettings(String settingsId, CompanyPayrollSettingsDTO settingsDTO);
    
    Optional<CompanyPayrollSettingsModel> getSettingsByCompanyId(String companyId);
    
    Optional<CompanyPayrollSettingsModel> getSettingsBySettingsId(String settingsId);
    
    List<CompanyPayrollSettingsModel> getAllSettingsByCompanyId(String companyId);
    
    boolean deleteSettings(String settingsId);
    
    boolean deactivateSettings(String settingsId);
    
    CompanyPayrollSettingsModel getActiveSettingsForCompany(String companyId);
} 