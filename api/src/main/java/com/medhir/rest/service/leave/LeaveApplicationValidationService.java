package com.medhir.rest.service.leave;

import com.medhir.rest.dto.EmployeeWithLeaveDetailsDTO;
import com.medhir.rest.exception.PermissionDeniedException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.settings.CompanyPayrollSettingsModel;
import com.medhir.rest.repository.settings.CompanyPayrollSettingsRepository;
import com.medhir.rest.service.employee.EmployeeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class LeaveApplicationValidationService {

    @Autowired
    private CompanyPayrollSettingsRepository payrollSettingsRepository;

    @Autowired
    private EmployeeService employeeService;

    /**
     * Validate if leave application is allowed for the given dates
     * @param employeeId Employee ID
     * @param leaveDates List of leave dates
     * @throws PermissionDeniedException if leave application is not allowed
     */
    public void validateLeaveApplication(String employeeId, List<LocalDate> leaveDates) {
        log.info("Validating leave application for employee: {} with dates: {}", employeeId, leaveDates);
        
        // Get employee details to find company ID
        String companyId = getEmployeeCompanyId(employeeId);
        
        // Get or create payroll settings with defaults
        CompanyPayrollSettingsModel settings = getPayrollSettingsWithDefaults(companyId);
        LocalDate currentDate = LocalDate.now();
        
        log.info("Current date: {}, Payroll settings - Enablement: {}, Freeze after: {} days", 
                 currentDate, settings.getPayrollEnablementDate(), settings.getFreezeAfterDays());
        
        // Check each leave date
        for (LocalDate leaveDate : leaveDates) {
            validateLeaveDate(leaveDate, currentDate, settings, companyId);
        }
        
        log.info("Leave application validation completed successfully for employee: {}", employeeId);
    }

    /**
     * Get employee's company ID
     */
    private String getEmployeeCompanyId(String employeeId) {
        Optional<EmployeeWithLeaveDetailsDTO> employeeOpt = employeeService.getEmployeeById(employeeId);
        if (employeeOpt.isEmpty()) {
            throw new ResourceNotFoundException("Employee not found with ID: " + employeeId);
        }
        
        String companyId = employeeOpt.get().getCompanyId();
        log.info("Employee {} belongs to company: {}", employeeId, companyId);
        return companyId;
    }

    /**
     * Get payroll settings with default values if not found
     */
    private CompanyPayrollSettingsModel getPayrollSettingsWithDefaults(String companyId) {
        Optional<CompanyPayrollSettingsModel> settingsOpt = payrollSettingsRepository.findByCompanyId(companyId);
        
        if (settingsOpt.isPresent()) {
            CompanyPayrollSettingsModel settings = settingsOpt.get();
            // Ensure default values if any are null
            if (settings.getPayrollEnablementDate() == null) {
                settings.setPayrollEnablementDate(1);
            }
            if (settings.getFreezeAfterDays() == null) {
                settings.setFreezeAfterDays(15);
            }
            return settings;
        }
        
        // Create default settings if none found
        log.info("No payroll settings found for company: {}, using defaults", companyId);
        CompanyPayrollSettingsModel defaultSettings = new CompanyPayrollSettingsModel();
        defaultSettings.setCompanyId(companyId);
        defaultSettings.setPayrollEnablementDate(1);
        defaultSettings.setFreezeAfterDays(15);
        return defaultSettings;
    }

    /**
     * Validate if leave status update is allowed for the given leave dates
     * @param employeeId Employee ID
     * @param leaveDates List of leave dates
     * @throws PermissionDeniedException if leave update is not allowed
     */
    public void validateLeaveStatusUpdate(String employeeId, List<LocalDate> leaveDates) {
        log.info("Validating leave status update for employee: {} with dates: {}", employeeId, leaveDates);
        
        // Get employee details to find company ID
        String companyId = getEmployeeCompanyId(employeeId);
        
        // Get or create payroll settings with defaults
        CompanyPayrollSettingsModel settings = getPayrollSettingsWithDefaults(companyId);
        LocalDate currentDate = LocalDate.now();
        
        // Check each leave date
        for (LocalDate leaveDate : leaveDates) {
            validateLeaveDate(leaveDate, currentDate, settings, companyId);
        }
        
        log.info("Leave status update validation completed successfully for employee: {}", employeeId);
    }

    /**
     * Validate a single leave date against freeze rules
     */
    private void validateLeaveDate(LocalDate leaveDate, LocalDate currentDate, 
                                 CompanyPayrollSettingsModel settings, String companyId) {
        
        // Check if leave date is in the future (not allowed)
        if (leaveDate.isAfter(currentDate)) {
            throw new PermissionDeniedException("Cannot apply leave for future dates: " + leaveDate);
        }

        // Check if leave date is more than 1 month in the past (not allowed)
        LocalDate oneMonthAgo = currentDate.minusMonths(1);
        if (leaveDate.isBefore(oneMonthAgo.withDayOfMonth(1))) {
            throw new PermissionDeniedException("Cannot apply leave for dates more than 1 month in the past: " + leaveDate);
        }

        // Check freeze rules for previous month
        if (isPreviousMonth(leaveDate, currentDate)) {
            validatePreviousMonthLeave(leaveDate, currentDate, settings, companyId);
        }
    }

    /**
     * Check if the leave date is in the previous month
     */
    private boolean isPreviousMonth(LocalDate leaveDate, LocalDate currentDate) {
        LocalDate previousMonth = currentDate.minusMonths(1);
        return leaveDate.getYear() == previousMonth.getYear() && 
               leaveDate.getMonth() == previousMonth.getMonth();
    }

    /**
     * Validate leave for previous month against freeze rules
     */
    private void validatePreviousMonthLeave(LocalDate leaveDate, LocalDate currentDate, 
                                         CompanyPayrollSettingsModel settings, String companyId) {
        
        if (settings.getPayrollEnablementDate() == null || settings.getFreezeAfterDays() == null) {
            log.warn("Payroll settings incomplete for company: {}", companyId);
            return;
        }

        // Calculate freeze date
        LocalDate enablementDate = LocalDate.of(currentDate.getYear(), currentDate.getMonth(), 
                                               settings.getPayrollEnablementDate());
        LocalDate freezeDate = enablementDate.plusDays(settings.getFreezeAfterDays());

        // Check if current date is after freeze date
        if (currentDate.isAfter(freezeDate)) {
            String errorMessage = String.format(
                "Leave application is frozen for previous month. Freeze date: %s, Current date: %s. " +
                "You can only apply leave for current month or before the freeze date.",
                freezeDate, currentDate
            );
            log.warn("Leave application frozen for employee in company {} on date {}: {}", 
                     companyId, leaveDate, errorMessage);
            throw new PermissionDeniedException(errorMessage);
        }

        log.info("Leave application allowed for previous month date: {} (before freeze date: {})", 
                 leaveDate, freezeDate);
    }
} 