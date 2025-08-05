package com.medhir.Attendance.service.newmodel;

import com.medhir.Attendance.model.LeaveBalance;
import com.medhir.Attendance.model.LeaveModel;
import com.medhir.Attendance.repository.LeaveBalanceRepository;
import com.medhir.Attendance.repository.LeaveRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class AttendanceLeaveBalanceService {

    @Autowired
    private LeaveBalanceRepository leaveBalanceRepository;
    
    @Autowired
    private LeaveRepository leaveRepository;

    /**
     * Update leave balance for attendance processing
     * @param employeeId Employee ID
     * @param year Year
     * @param month Month (1-12)
     * @param amount Amount to add/subtract
     * @param isAdding true to add, false to subtract
     */
    public void updateLeaveBalance(String employeeId, int year, int month, float amount, boolean isAdding) {
        try {
            // Find or create leave balance for the month
            LeaveBalance leaveBalance = getOrCreateLeaveBalance(employeeId, year, month);
            
            double currentLeavesTaken = leaveBalance.getLeavesTakenInThisMonth();
            
            if (isAdding) {
                leaveBalance.setLeavesTakenInThisMonth(currentLeavesTaken + amount);
                log.info("Added {} leaves to balance for employee {} in {}-{} (new total: {})", 
                         amount, employeeId, year, month, leaveBalance.getLeavesTakenInThisMonth());
            } else {
                leaveBalance.setLeavesTakenInThisMonth(currentLeavesTaken - amount);
                log.info("Subtracted {} leaves from balance for employee {} in {}-{} (new total: {})", 
                         amount, employeeId, year, month, leaveBalance.getLeavesTakenInThisMonth());
            }
            
            leaveBalanceRepository.save(leaveBalance);
            
        } catch (Exception e) {
            log.error("Error updating leave balance for employee {} in {}-{}: {}", 
                     employeeId, year, month, e.getMessage());
            throw new RuntimeException("Failed to update leave balance", e);
        }
    }

    /**
     * Get or create leave balance for a specific month
     */
    private LeaveBalance getOrCreateLeaveBalance(String employeeId, int year, int month) {
        try {
            // Try to find existing balance
            Optional<LeaveBalance> existingBalance = leaveBalanceRepository.findByEmployeeIdAndNumericMonthAndYear(
                employeeId, month, year);
            
            if (existingBalance.isPresent()) {
                return existingBalance.get();
            }
            
            // Create new balance if not exists
            LeaveBalance newBalance = new LeaveBalance();
            newBalance.setEmployeeId(employeeId);
            newBalance.setNumericMonth(month);
            newBalance.setYear(year);
            newBalance.setMonth(getMonthName(month));
            
            // Initialize with default values
            newBalance.setAnnualLeavesEarned(0.0);
            newBalance.setCompOffLeavesEarned(0.0);
            newBalance.setAnnualLeavesCarryForwarded(0.0);
            newBalance.setCompOffLeavesCarryForwarded(0.0);
            newBalance.setLeavesTakenInThisMonth(0.0);
            newBalance.setTotalAnnualLeavesEarnedSinceJanuary(0.0);
            newBalance.setTotalCompOffLeavesEarnedSinceJanuary(0.0);
            newBalance.setLeavesTakenThisYear(0.0);
            newBalance.setLeavesCarriedFromPreviousYear(0.0);
            
            log.info("Created new leave balance for employee {} in {}-{}", employeeId, year, month);
            return leaveBalanceRepository.save(newBalance);
            
        } catch (Exception e) {
            log.error("Error getting/creating leave balance for employee {} in {}-{}: {}", 
                     employeeId, year, month, e.getMessage());
            throw new RuntimeException("Failed to get/create leave balance", e);
        }
    }

    /**
     * Check if employee has approved leave for a specific date
     * Fetches all approved leaves and checks if the date matches
     */
    public boolean hasApprovedLeave(String employeeId, LocalDate date) {
        try {
            // Debug: First check if we can find any leaves for this employee
            List<LeaveModel> allLeaves = leaveRepository.findByEmployeeId(employeeId);
            log.info("Found {} total leaves for employee {}: {}", 
                     allLeaves.size(), employeeId, 
                     allLeaves.stream().map(leave -> leave.getStatus()).toList());
            
            // Try different approaches to find approved leaves
            List<LeaveModel> allApprovedLeaves = leaveRepository.findByEmployeeIdAndStatusApproved(employeeId);
            
            if (allApprovedLeaves.isEmpty()) {
                // Try case-insensitive search
                allApprovedLeaves = leaveRepository.findByEmployeeIdAndStatusApprovedCaseInsensitive(employeeId);
                log.info("Tried case-insensitive search, found {} approved leaves", allApprovedLeaves.size());
            }
            
            if (allApprovedLeaves.isEmpty()) {
                log.info("Employee {} has no approved leaves (tried both exact and case-insensitive search)", employeeId);
                return false;
            }
            
            log.info("Found {} approved leaves for employee {}: {}", 
                     allApprovedLeaves.size(), employeeId,
                     allApprovedLeaves.stream()
                         .map(leave -> leave.getLeaveId() + " (" + leave.getStatus() + ")")
                         .toList());
            
            // Convert the target date to Date for comparison
            Date targetDate = Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
            
            // Check if any leave contains the target date
            List<LeaveModel> matchingLeaves = new ArrayList<>();
            
            for (LeaveModel leave : allApprovedLeaves) {
                if (leave.getLeaveDates() != null) {
                    log.info("Checking leave {} with dates: {}", 
                             leave.getLeaveId(), leave.getLeaveDates());
                    
                    for (LocalDate leaveDate : leave.getLeaveDates()) {
                        // Convert leave date to Date for comparison
                        Date leaveDateAsDate = Date.from(leaveDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
                        
                        log.info("Comparing target date {} with leave date {}: {}", 
                                 targetDate, leaveDateAsDate, targetDate.equals(leaveDateAsDate));
                        
                        if (targetDate.equals(leaveDateAsDate)) {
                            matchingLeaves.add(leave);
                            break; // Found a match, no need to check other dates in this leave
                        }
                    }
                }
            }
            
            boolean hasLeave = !matchingLeaves.isEmpty();
            
            if (hasLeave) {
                log.info("Employee {} has {} approved leave(s) on date {}: {}", 
                         employeeId, matchingLeaves.size(), date, 
                         matchingLeaves.stream()
                             .map(leave -> leave.getLeaveName() + " (" + leave.getShiftType() + ")")
                             .toList());
            } else {
                log.info("Employee {} has no approved leave on date {} (total approved leaves: {})", 
                         employeeId, date, allApprovedLeaves.size());
            }
            
            return hasLeave;
            
        } catch (Exception e) {
            log.error("Error checking approved leave for employee {} on date {}: {}", 
                     employeeId, date, e.getMessage());
            return false;
        }
    }

    /**
     * Get current month's leave balance
     */
    public LeaveBalance getCurrentMonthBalance(String employeeId) {
        LocalDate now = LocalDate.now();
        return getOrCreateLeaveBalance(employeeId, now.getYear(), now.getMonthValue());
    }

    /**
     * Get approved leave details for an employee on a specific date
     */
    public List<LeaveModel> getApprovedLeavesForDate(String employeeId, LocalDate date) {
        try {
            // Fetch all approved leaves for the employee
            List<LeaveModel> allApprovedLeaves = leaveRepository.findByEmployeeIdAndStatusApproved(employeeId);
            
            if (allApprovedLeaves.isEmpty()) {
                log.info("Employee {} has no approved leaves", employeeId);
                return List.of();
            }
            
            // Convert the target date to Date for comparison
            Date targetDate = Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
            
            // Find leaves that contain the target date
            List<LeaveModel> matchingLeaves = new ArrayList<>();
            
            for (LeaveModel leave : allApprovedLeaves) {
                if (leave.getLeaveDates() != null) {
                    for (LocalDate leaveDate : leave.getLeaveDates()) {
                        // Convert leave date to Date for comparison
                        Date leaveDateAsDate = Date.from(leaveDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
                        
                        if (targetDate.equals(leaveDateAsDate)) {
                            matchingLeaves.add(leave);
                            break; // Found a match, no need to check other dates in this leave
                        }
                    }
                }
            }
            
            log.info("Found {} approved leave(s) for employee {} on date {}", matchingLeaves.size(), employeeId, date);
            return matchingLeaves;
            
        } catch (Exception e) {
            log.error("Error getting approved leaves for employee {} on date {}: {}", 
                     employeeId, date, e.getMessage());
            return List.of();
        }
    }

    /**
     * Get approved leaves for an employee in a date range
     */
    public List<LeaveModel> getApprovedLeavesForDateRange(String employeeId, LocalDate startDate, LocalDate endDate) {
        try {
            // Convert LocalDate to Date for MongoDB query
            Date startDateAsDate = Date.from(startDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
            Date endDateAsDate = Date.from(endDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
            List<LeaveModel> approvedLeaves = leaveRepository.findByEmployeeIdAndStatusAndLeaveDatesBetween(employeeId, startDateAsDate, endDateAsDate);
            log.info("Found {} approved leave(s) for employee {} between {} and {}", 
                     approvedLeaves.size(), employeeId, startDate, endDate);
            return approvedLeaves;
        } catch (Exception e) {
            log.error("Error getting approved leaves for employee {} between {} and {}: {}", 
                     employeeId, startDate, endDate, e.getMessage());
            return List.of();
        }
    }

    /**
     * Helper method to convert month number to month name
     */
    private String getMonthName(int month) {
        String[] monthNames = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        };
        return monthNames[month - 1];
    }
} 