package com.medhir.rest.service.leave;

import com.medhir.rest.model.leave.LeaveModel;
import com.medhir.rest.model.settings.CompanyPayrollSettingsModel;
import com.medhir.rest.repository.leave.LeaveRepository;
import com.medhir.rest.repository.settings.CompanyPayrollSettingsRepository;
import com.medhir.rest.service.company.CompanyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class LeaveExpirationJobService {

    @Autowired
    private CompanyPayrollSettingsRepository payrollSettingsRepository;

    @Autowired
    private CompanyService companyService;

    @Autowired
    private LeaveRepository leaveRepository;

    /**
     * Daily scheduled job to expire leaves past freeze date
     * Runs at 1:00 AM every day
     */
    @Scheduled(cron = "0 0 1 * * ?")
    public void expireLeavesPastFreezeDate() {
        try {
            log.info("Starting leave expiration job at {}", LocalDate.now());
            
            // Get all companies
            List<String> allCompanyIds = companyService.getAllCompanyIds();
            log.info("Found {} companies to process", allCompanyIds.size());
            
            int totalExpiredLeaves = 0;
            int totalCompaniesProcessed = 0;
            
            for (String companyId : allCompanyIds) {
                try {
                    int expiredLeaves = processCompanyLeaves(companyId);
                    if (expiredLeaves > 0) {
                        totalExpiredLeaves += expiredLeaves;
                        log.info("Expired {} leaves for company: {}", expiredLeaves, companyId);
                    }
                    totalCompaniesProcessed++;
                    
                } catch (Exception e) {
                    log.error("Error processing leaves for company {}: {}", companyId, e.getMessage());
                }
            }
            
            log.info("Leave expiration job completed. Companies processed: {}, Total leaves expired: {}", 
                     totalCompaniesProcessed, totalExpiredLeaves);
            
        } catch (Exception e) {
            log.error("Error in leave expiration job: {}", e.getMessage());
        }
    }

    /**
     * Process leaves for a specific company
     */
    private int processCompanyLeaves(String companyId) {
        try {
            // Get company payroll settings
            Optional<CompanyPayrollSettingsModel> settingsOpt = payrollSettingsRepository.findByCompanyId(companyId);
            if (settingsOpt.isEmpty()) {
                log.info("No payroll settings found for company: {}, skipping", companyId);
                return 0;
            }

            CompanyPayrollSettingsModel settings = settingsOpt.get();
            LocalDate currentDate = LocalDate.now();
            
            // Calculate freeze date
            LocalDate enablementDate = LocalDate.of(currentDate.getYear(), currentDate.getMonth(), 
                                                   settings.getPayrollEnablementDate());
            LocalDate freezeDate = enablementDate.plusDays(settings.getFreezeAfterDays());
            
            log.info("Company: {}, Current date: {}, Freeze date: {}", companyId, currentDate, freezeDate);
            
            // Check if current date is after freeze date
            if (!currentDate.isAfter(freezeDate)) {
                log.info("Current date {} is not after freeze date {} for company: {}, skipping", 
                         currentDate, freezeDate, companyId);
                return 0;
            }
            
            log.info("Current date {} is after freeze date {} for company: {}, processing leaves", 
                     currentDate, freezeDate, companyId);
            
            // Get all pending leaves for this company
            List<LeaveModel> pendingLeaves = leaveRepository.findByCompanyIdAndStatus(companyId, "Pending");
            log.info("Found {} pending leaves for company: {}", pendingLeaves.size(), companyId);
            
            int expiredCount = 0;
            LocalDate previousMonth = currentDate.minusMonths(1);
            
            for (LeaveModel leave : pendingLeaves) {
                try {
                    if (shouldExpireLeave(leave, previousMonth, freezeDate)) {
                        expireLeave(leave);
                        expiredCount++;
                    }
                } catch (Exception e) {
                    log.error("Error processing leave {} for company {}: {}", 
                             leave.getLeaveId(), companyId, e.getMessage());
                }
            }
            
            log.info("Expired {} leaves for company: {}", expiredCount, companyId);
            return expiredCount;
            
        } catch (Exception e) {
            log.error("Error processing company leaves for company {}: {}", companyId, e.getMessage());
            return 0;
        }
    }

    /**
     * Check if a leave should be expired
     */
    private boolean shouldExpireLeave(LeaveModel leave, LocalDate previousMonth, LocalDate freezeDate) {
        try {
            // Check if any leave date is in the previous month and before freeze date
            for (LocalDate leaveDate : leave.getLeaveDates()) {
                if (isInPreviousMonth(leaveDate, previousMonth) && leaveDate.isBefore(freezeDate)) {
                    log.info("Leave {} has date {} in previous month and before freeze date {}, should expire", 
                             leave.getLeaveId(), leaveDate, freezeDate);
                    return true;
                }
            }
            
            return false;
            
        } catch (Exception e) {
            log.error("Error checking if leave should expire: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Check if the leave date is in the previous month
     */
    private boolean isInPreviousMonth(LocalDate leaveDate, LocalDate previousMonth) {
        return leaveDate.getYear() == previousMonth.getYear() && 
               leaveDate.getMonth() == previousMonth.getMonth();
    }

    /**
     * Expire a leave by updating its status
     */
    private void expireLeave(LeaveModel leave) {
        try {
            leave.setStatus("Expired");
            leave.setRemarks("Automatically expired - past freeze date");
            
            leaveRepository.save(leave);
            
            log.info("Expired leave: {} for employee: {} with dates: {}", 
                     leave.getLeaveId(), leave.getEmployeeId(), leave.getLeaveDates());
            
        } catch (Exception e) {
            log.error("Error expiring leave {}: {}", leave.getLeaveId(), e.getMessage());
        }
    }

    /**
     * Manual trigger for leave expiration job
     */
    public void manuallyTriggerLeaveExpiration() {
        try {
            log.info("Manually triggering leave expiration job");
            expireLeavesPastFreezeDate();
        } catch (Exception e) {
            log.error("Error in manual leave expiration trigger: {}", e.getMessage());
        }
    }

    /**
     * Process leaves for a specific company (manual trigger)
     */
    public int processCompanyLeavesManually(String companyId) {
        try {
            log.info("Manually processing leaves for company: {}", companyId);
            return processCompanyLeaves(companyId);
        } catch (Exception e) {
            log.error("Error in manual company leave processing for company {}: {}", companyId, e.getMessage());
            return 0;
        }
    }
} 