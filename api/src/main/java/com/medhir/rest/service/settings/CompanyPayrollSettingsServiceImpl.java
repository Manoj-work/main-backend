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
        
        // Check if settings already exist for this company
        if (settingsRepository.existsByCompanyId(settingsDTO.getCompanyId())) {
            throw new IllegalArgumentException("Payroll settings already exist for company " + settingsDTO.getCompanyId());
        }
        
        // Generate settings ID if not provided
        if (settingsDTO.getSettingsId() == null || settingsDTO.getSettingsId().trim().isEmpty()) {
            settingsDTO.setSettingsId("PS_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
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
        settings.setPayrollEnablementDate(settingsDTO.getPayrollEnablementDate());
        settings.setFreezeAfterDays(settingsDTO.getFreezeAfterDays());
        settings.setDescription(settingsDTO.getDescription());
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
        existingSettings.setPayrollEnablementDate(settingsDTO.getPayrollEnablementDate());
        existingSettings.setFreezeAfterDays(settingsDTO.getFreezeAfterDays());
        existingSettings.setDescription(settingsDTO.getDescription());
        existingSettings.setUpdatedAt(LocalDateTime.now());
        
        CompanyPayrollSettingsModel updatedSettings = settingsRepository.save(existingSettings);
        log.info("Updated payroll settings: {} for company: {}", settingsId, updatedSettings.getCompanyId());
        
        return updatedSettings;
    }

    @Override
    public Optional<CompanyPayrollSettingsModel> getSettingsByCompanyId(String companyId) {
        log.info("Fetching payroll settings for company: {}", companyId);
        return settingsRepository.findByCompanyId(companyId);
    }

    @Override
    public List<CompanyPayrollSettingsModel> getAllSettingsByCompanyId(String companyId) {
        log.info("Fetching all payroll settings for company: {}", companyId);
        return settingsRepository.findAllByCompanyId(companyId);
    }
} 