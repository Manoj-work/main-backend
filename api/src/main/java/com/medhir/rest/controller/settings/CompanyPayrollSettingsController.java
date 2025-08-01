package com.medhir.rest.controller.settings;

import com.medhir.rest.dto.settings.CompanyPayrollSettingsDTO;
import com.medhir.rest.model.settings.CompanyPayrollSettingsModel;
import com.medhir.rest.service.settings.CompanyPayrollSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/settings/payroll")
@RequiredArgsConstructor
@Slf4j
public class CompanyPayrollSettingsController {

    private final CompanyPayrollSettingsService settingsService;

    @PostMapping("/create")
    public ResponseEntity<CompanyPayrollSettingsModel> createSettings(@Valid @RequestBody CompanyPayrollSettingsDTO settingsDTO) {
        log.info("Creating payroll settings for company: {}", settingsDTO.getCompanyId());
        
        try {
            CompanyPayrollSettingsModel createdSettings = settingsService.createSettings(settingsDTO);
            return ResponseEntity.status(HttpStatus.CREATED).body(createdSettings);
        } catch (IllegalArgumentException e) {
            log.error("Error creating payroll settings: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Unexpected error creating payroll settings", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/update/{settingsId}")
    public ResponseEntity<CompanyPayrollSettingsModel> updateSettings(
            @PathVariable String settingsId,
            @Valid @RequestBody CompanyPayrollSettingsDTO settingsDTO) {
        log.info("Updating payroll settings: {} for company: {}", settingsId, settingsDTO.getCompanyId());
        
        try {
            CompanyPayrollSettingsModel updatedSettings = settingsService.updateSettings(settingsId, settingsDTO);
            return ResponseEntity.ok(updatedSettings);
        } catch (Exception e) {
            log.error("Error updating payroll settings: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/company/{companyId}")
    public ResponseEntity<CompanyPayrollSettingsModel> getActiveSettingsByCompanyId(@PathVariable String companyId) {
        log.info("Fetching active payroll settings for company: {}", companyId);
        
        try {
            Optional<CompanyPayrollSettingsModel> settings = settingsService.getSettingsByCompanyId(companyId);
            return settings.map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (Exception e) {
            log.error("Error fetching payroll settings for company: {}", companyId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{settingsId}")
    public ResponseEntity<CompanyPayrollSettingsModel> getSettingsBySettingsId(@PathVariable String settingsId) {
        log.info("Fetching payroll settings with ID: {}", settingsId);
        
        try {
            Optional<CompanyPayrollSettingsModel> settings = settingsService.getSettingsBySettingsId(settingsId);
            return settings.map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (Exception e) {
            log.error("Error fetching payroll settings with ID: {}", settingsId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/company/{companyId}/all")
    public ResponseEntity<List<CompanyPayrollSettingsModel>> getAllSettingsByCompanyId(@PathVariable String companyId) {
        log.info("Fetching all payroll settings for company: {}", companyId);
        
        try {
            List<CompanyPayrollSettingsModel> settings = settingsService.getAllSettingsByCompanyId(companyId);
            return ResponseEntity.ok(settings);
        } catch (Exception e) {
            log.error("Error fetching all payroll settings for company: {}", companyId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/{settingsId}")
    public ResponseEntity<String> deleteSettings(@PathVariable String settingsId) {
        log.info("Deleting payroll settings: {}", settingsId);
        
        try {
            boolean deleted = settingsService.deleteSettings(settingsId);
            if (deleted) {
                return ResponseEntity.ok("Payroll settings deleted successfully");
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("Error deleting payroll settings: {}", settingsId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/{settingsId}/deactivate")
    public ResponseEntity<String> deactivateSettings(@PathVariable String settingsId) {
        log.info("Deactivating payroll settings: {}", settingsId);
        
        try {
            boolean deactivated = settingsService.deactivateSettings(settingsId);
            if (deactivated) {
                return ResponseEntity.ok("Payroll settings deactivated successfully");
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("Error deactivating payroll settings: {}", settingsId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/company/{companyId}/active")
    public ResponseEntity<CompanyPayrollSettingsModel> getActiveSettingsForCompany(@PathVariable String companyId) {
        log.info("Fetching active payroll settings for company: {}", companyId);
        
        try {
            CompanyPayrollSettingsModel settings = settingsService.getActiveSettingsForCompany(companyId);
            return ResponseEntity.ok(settings);
        } catch (Exception e) {
            log.error("Error fetching active payroll settings for company: {}", companyId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
} 