package com.medhir.Attendance.service;

import com.medhir.Attendance.model.LeaveModel;
import com.medhir.Attendance.repository.LeaveRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
@Slf4j
public class AttendanceLeaveBalanceService {

    @Autowired
    private LeaveRepository leaveRepository;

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


} 