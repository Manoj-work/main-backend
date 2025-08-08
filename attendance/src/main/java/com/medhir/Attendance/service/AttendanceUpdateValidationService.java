package com.medhir.Attendance.service;

import com.medhir.Attendance.exception.AttendanceUpdateException;
import com.medhir.Attendance.model.CompanyPayrollSettingsModel;
import com.medhir.Attendance.model.Employee;
import com.medhir.Attendance.repository.CompanyPayrollSettingsRepository;
import com.medhir.Attendance.repository.EmployeeRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Optional;

@Service
@Slf4j
public class AttendanceUpdateValidationService {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private CompanyPayrollSettingsRepository payrollSettingsRepository;

    /**
     * Validate if attendance update is allowed for the given date and updatedBy employee
     */
    public void validateAttendanceUpdate(String updatedBy, LocalDate targetDate) {
        try {
            // Get employee details to find company ID
            Optional<Employee> employeeOpt = employeeRepository.findByEmployeeId(updatedBy);
            if (employeeOpt.isEmpty()) {
                log.warn("Employee {} not found for attendance update validation", updatedBy);
                throw new AttendanceUpdateException("Employee not found for validation");
            }

            Employee employee = employeeOpt.get();
            String companyId = employee.getCompanyId();

            if (companyId == null) {
                log.warn("Employee {} has no company ID", updatedBy);
                throw new AttendanceUpdateException("Employee company information not available");
            }

            // Get payroll settings for the company
            Optional<CompanyPayrollSettingsModel> settingsOpt = payrollSettingsRepository.findByCompanyId(companyId);
            if (settingsOpt.isEmpty()) {
                log.warn("No payroll settings found for company {}", companyId);
                // If no settings found, allow the update (no restrictions)
                return;
            }

            CompanyPayrollSettingsModel settings = settingsOpt.get();

            // Check if attendance update is allowed
            if (!isAttendanceUpdateAllowed(settings, targetDate)) {
                String errorMessage = getAttendanceUpdateErrorMessage(settings, targetDate);
                log.warn("Attendance update not allowed for employee {} on date {}: {}", 
                         updatedBy, targetDate, errorMessage);
                throw new AttendanceUpdateException(errorMessage);
            }

            log.info("Attendance update validated successfully for employee {} on date {}", updatedBy, targetDate);

        } catch (AttendanceUpdateException e) {
            // Re-throw validation exceptions
            throw e;
        } catch (Exception e) {
            log.error("Error validating attendance update for employee {} on date {}: {}", 
                     updatedBy, targetDate, e.getMessage());
            throw new AttendanceUpdateException("Error validating attendance update: " + e.getMessage());
        }
    }

    /**
     * Validate if attendance update is allowed for multiple dates
     */
    public void validateAttendanceUpdateForMultipleDates(String updatedBy, java.util.List<LocalDate> targetDates) {
        for (LocalDate targetDate : targetDates) {
            validateAttendanceUpdate(updatedBy, targetDate);
        }
    }

    /**
     * Check if attendance update is allowed for the given date based on payroll settings
     * Allows current month updates, but restricts previous month updates based on freeze date
     */
    private boolean isAttendanceUpdateAllowed(CompanyPayrollSettingsModel settings, LocalDate targetDate) {
        LocalDate currentDate = LocalDate.now();
        
        // Always allow updates for current month
        if (targetDate.getYear() == currentDate.getYear() && 
            targetDate.getMonth() == currentDate.getMonth()) {
            return true;
        }
        
        // For previous months, check if we're within the allowed window
        LocalDate previousMonth = currentDate.minusMonths(1);
        if (targetDate.getYear() == previousMonth.getYear() && 
            targetDate.getMonth() == previousMonth.getMonth()) {
            
            // Check if current date is within the allowed window (enablement date to freeze date)
            if (settings.getPayrollEnablementDate() == null || settings.getFreezeAfterDays() == null) {
                return false;
            }
            
            LocalDate enablementDate = LocalDate.of(currentDate.getYear(), currentDate.getMonth(), settings.getPayrollEnablementDate());
            LocalDate freezeDate = enablementDate.plusDays(settings.getFreezeAfterDays());
            
            return currentDate.isAfter(enablementDate) && currentDate.isBefore(freezeDate);
        }
        
        // For any other month, not allowed
        return false;
    }

    /**
     * Get error message for attendance update restriction
     */
    private String getAttendanceUpdateErrorMessage(CompanyPayrollSettingsModel settings, LocalDate targetDate) {
        LocalDate currentDate = LocalDate.now();
        
        if (targetDate.getYear() == currentDate.getYear() && 
            targetDate.getMonth() == currentDate.getMonth()) {
            return "Attendance updates are allowed for current month";
        }
        
        LocalDate previousMonth = currentDate.minusMonths(1);
        if (targetDate.getYear() == previousMonth.getYear() && 
            targetDate.getMonth() == previousMonth.getMonth()) {
            
            if (settings.getPayrollEnablementDate() == null || settings.getFreezeAfterDays() == null) {
                return "Payroll settings not configured for attendance updates";
            }
            
            LocalDate enablementDate = LocalDate.of(currentDate.getYear(), currentDate.getMonth(), settings.getPayrollEnablementDate());
            LocalDate freezeDate = enablementDate.plusDays(settings.getFreezeAfterDays());
            
            if (currentDate.isBefore(enablementDate)) {
                return String.format("Attendance updates for previous month are not allowed before %s", 
                    enablementDate.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy")));
            } else if (currentDate.isAfter(freezeDate)) {
                return String.format("Attendance updates for previous month are frozen after %s", 
                    freezeDate.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy")));
            }
        }
        
        return "Attendance updates are not allowed for this month";
    }
} 