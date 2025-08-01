package com.medhir.rest.service.settings;

import com.medhir.rest.dto.settings.CompanyPayrollSettingsDTO;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.settings.CompanyPayrollSettingsModel;
import com.medhir.rest.repository.settings.CompanyPayrollSettingsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CompanyPayrollSettingsServiceImpl implements CompanyPayrollSettingsService {

    private final CompanyPayrollSettingsRepository settingsRepository;

    @Override
    public CompanyPayrollSettingsModel createSettings(CompanyPayrollSettingsDTO settingsDTO) {
        log.info("Creating payroll settings for company: {}", settingsDTO.getCompanyId());
        
        // Generate settings ID if not provided
        if (settingsDTO.getSettingsId() == null || settingsDTO.getSettingsId().trim().isEmpty()) {
            settingsDTO.setSettingsId("PS_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        
        // Check if settings already exist for this company
        if (settingsRepository.existsByCompanyIdAndSettingsId(settingsDTO.getCompanyId(), settingsDTO.getSettingsId())) {
            throw new IllegalArgumentException("Settings with ID " + settingsDTO.getSettingsId() + " already exists for company " + settingsDTO.getCompanyId());
        }
        
        CompanyPayrollSettingsModel settings = new CompanyPayrollSettingsModel();
        settings.setCompanyId(settingsDTO.getCompanyId());
        settings.setSettingsId(settingsDTO.getSettingsId());
        settings.setBasicPercentage(settingsDTO.getBasicPercentage());
        settings.setHraPercentage(settingsDTO.getHraPercentage());
        settings.setEmployerPfPercentage(settingsDTO.getEmployerPfPercentage());
        settings.setEmployeePfPercentage(settingsDTO.getEmployeePfPercentage());
        settings.setPfCap(settingsDTO.getPfCap());
        settings.setProfessionalTaxThreshold(settingsDTO.getProfessionalTaxThreshold());
        settings.setProfessionalTaxAmountAboveThreshold(settingsDTO.getProfessionalTaxAmountAboveThreshold());
        settings.setProfessionalTaxAmountBelowThreshold(settingsDTO.getProfessionalTaxAmountBelowThreshold());
        settings.setDescription(settingsDTO.getDescription());
        settings.setIsActive(settingsDTO.getIsActive());
        settings.setCreatedAt(LocalDateTime.now());
        settings.setUpdatedAt(LocalDateTime.now());
        
        CompanyPayrollSettingsModel savedSettings = settingsRepository.save(settings);
        log.info("Created payroll settings with ID: {} for company: {}", savedSettings.getSettingsId(), savedSettings.getCompanyId());
        
        return savedSettings;
    }

    @Override
    public CompanyPayrollSettingsModel updateSettings(String settingsId, CompanyPayrollSettingsDTO settingsDTO) {
        log.info("Updating payroll settings: {} for company: {}", settingsId, settingsDTO.getCompanyId());
        
        CompanyPayrollSettingsModel existingSettings = settingsRepository.findBySettingsId(settingsId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll settings not found with ID: " + settingsId));
        
        // Update fields
        existingSettings.setBasicPercentage(settingsDTO.getBasicPercentage());
        existingSettings.setHraPercentage(settingsDTO.getHraPercentage());
        existingSettings.setEmployerPfPercentage(settingsDTO.getEmployerPfPercentage());
        existingSettings.setEmployeePfPercentage(settingsDTO.getEmployeePfPercentage());
        existingSettings.setPfCap(settingsDTO.getPfCap());
        existingSettings.setProfessionalTaxThreshold(settingsDTO.getProfessionalTaxThreshold());
        existingSettings.setProfessionalTaxAmountAboveThreshold(settingsDTO.getProfessionalTaxAmountAboveThreshold());
        existingSettings.setProfessionalTaxAmountBelowThreshold(settingsDTO.getProfessionalTaxAmountBelowThreshold());
        existingSettings.setDescription(settingsDTO.getDescription());
        existingSettings.setIsActive(settingsDTO.getIsActive());
        existingSettings.setUpdatedAt(LocalDateTime.now());
        
        CompanyPayrollSettingsModel updatedSettings = settingsRepository.save(existingSettings);
        log.info("Updated payroll settings: {} for company: {}", settingsId, updatedSettings.getCompanyId());
        
        return updatedSettings;
    }

    @Override
    public Optional<CompanyPayrollSettingsModel> getSettingsByCompanyId(String companyId) {
        log.debug("Fetching active payroll settings for company: {}", companyId);
        return settingsRepository.findByCompanyIdAndIsActiveTrue(companyId);
    }

    @Override
    public Optional<CompanyPayrollSettingsModel> getSettingsBySettingsId(String settingsId) {
        log.debug("Fetching payroll settings with ID: {}", settingsId);
        return settingsRepository.findBySettingsId(settingsId);
    }

    @Override
    public List<CompanyPayrollSettingsModel> getAllSettingsByCompanyId(String companyId) {
        log.debug("Fetching all payroll settings for company: {}", companyId);
        return settingsRepository.findAll().stream()
                .filter(settings -> settings.getCompanyId().equals(companyId))
                .toList();
    }

    @Override
    public boolean deleteSettings(String settingsId) {
        log.info("Deleting payroll settings: {}", settingsId);
        
        Optional<CompanyPayrollSettingsModel> settings = settingsRepository.findBySettingsId(settingsId);
        if (settings.isPresent()) {
            settingsRepository.delete(settings.get());
            log.info("Deleted payroll settings: {}", settingsId);
            return true;
        }
        
        log.warn("Payroll settings not found for deletion: {}", settingsId);
        return false;
    }

    @Override
    public boolean deactivateSettings(String settingsId) {
        log.info("Deactivating payroll settings: {}", settingsId);
        
        Optional<CompanyPayrollSettingsModel> settings = settingsRepository.findBySettingsId(settingsId);
        if (settings.isPresent()) {
            CompanyPayrollSettingsModel existingSettings = settings.get();
            existingSettings.setIsActive(false);
            existingSettings.setUpdatedAt(LocalDateTime.now());
            settingsRepository.save(existingSettings);
            log.info("Deactivated payroll settings: {}", settingsId);
            return true;
        }
        
        log.warn("Payroll settings not found for deactivation: {}", settingsId);
        return false;
    }

    @Override
    public CompanyPayrollSettingsModel getActiveSettingsForCompany(String companyId) {
        log.debug("Fetching active payroll settings for company: {}", companyId);
        
        return settingsRepository.findByCompanyIdAndIsActiveTrue(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("No active payroll settings found for company: " + companyId));
    }
} 