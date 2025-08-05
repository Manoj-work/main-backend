package com.medhir.Attendance.service.newmodel;

import com.medhir.Attendance.dto.newmodel.AttendanceStatus;
import com.medhir.Attendance.exception.CustomException;
import com.medhir.Attendance.exception.DateWiseAttendanceException;
import com.medhir.Attendance.model.DepartmentModel;
import com.medhir.Attendance.model.Employee;
import com.medhir.Attendance.model.PublicHolidayModel;
import com.medhir.Attendance.model.newmodel.DateWiseAttendance;
import com.medhir.Attendance.repository.DepartmentRepository;
import com.medhir.Attendance.repository.EmployeeRepository;
import com.medhir.Attendance.repository.PublicHolidayRepository;
import com.medhir.Attendance.repository.newmodel.DateWiseAttendanceRepository;
import com.medhir.Attendance.util.EpochUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;

@Service
@Slf4j
public class AttendanceProcessingService {

    @Autowired
    private DateWiseAttendanceRepository attendanceRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private PublicHolidayRepository publicHolidayRepository;
    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private AttendanceLeaveBalanceService leaveBalanceService;

    // These would be injected from existing repositories
    // For now, I'll create placeholder methods that you can implement
    // with your actual repository calls

    /**
     * Process attendance for manual marking - handles holidays and leave balance
     */
    public void processManualAttendance(DateWiseAttendance.EmployeeAttendance employeeAttendance, 
                                     String employeeId, 
                                     LocalDate date, 
                                     AttendanceStatus status,
                                     String updatedBy) {
        try {
            // Step 1: Check and set holiday status
            boolean isHoliday = checkAndSetHolidayStatus(employeeId, date);
            employeeAttendance.setHoliday(isHoliday);

            // Step 2: Process leave balance based on status
            processLeaveBalance(employeeId, date, status, employeeAttendance);

        } catch (Exception e) {
            log.error("Error processing manual attendance for employee {} on date {}: {}", 
                     employeeId, date, e.getMessage());
            throw new DateWiseAttendanceException("Failed to process manual attendance", e);
        }
    }

    /**
     * Check if the given date is a holiday for the employee
     */
    private boolean checkAndSetHolidayStatus(String employeeId, LocalDate date) {
        try {
            Employee employee = employeeRepository.findByEmployeeId(employeeId)
                    .orElseThrow(() -> new CustomException("Employee not found with ID: " + employeeId, HttpStatus.NOT_FOUND));

            String companyId = employee.getCompanyId();
            String departmentId = employee.getDepartment();

            if (companyId == null || departmentId == null) {
                log.warn("Employee {} missing companyId or departmentId, cannot determine holiday status", employeeId);
                return false;
            }

            log.info("Checking holiday status for employee {} (company: {}, department: {}) on date {}", 
                     employeeId, companyId, departmentId, date);

            // Check public holidays first
            boolean isPublicHoliday = checkPublicHoliday(companyId, date);
            if (isPublicHoliday) {
                log.info("Date {} is a public holiday for employee {}", date, employeeId);
                return true;
            }

            // Check weekly holidays
            boolean isWeeklyHoliday = checkWeeklyHoliday(departmentId, date);
            if (isWeeklyHoliday) {
                log.info("Date {} is a weekly holiday for employee {}", date, employeeId);
                return true;
            }

            log.info("Date {} is not a holiday for employee {}", date, employeeId);
            return false;
        } catch (Exception e) {
            log.error("Error checking holiday status for employee {} on date {}: {}", 
                     employeeId, date, e.getMessage());
            return false;
        }
    }

    /**
     * Check if the date is a public holiday for the company
     */
    private boolean checkPublicHoliday(String companyId, LocalDate date) {
        try {
            // Find public holidays for the company on the specific date
            List<PublicHolidayModel> publicHolidays = publicHolidayRepository.findByCompanyIdAndDateBetween(
                companyId, date, date);
            
            boolean isPublicHoliday = !publicHolidays.isEmpty();
            
            if (isPublicHoliday) {
                log.info("Found public holiday(s) for company {} on date {}: {}", 
                         companyId, date, publicHolidays.stream()
                             .map(PublicHolidayModel::getHolidayName)
                             .toList());
            }
            
            return isPublicHoliday;
        } catch (Exception e) {
            log.error("Error checking public holiday for company {} on date {}: {}", 
                     companyId, date, e.getMessage());
            return false;
        }
    }

    /**
     * Check if the date is a weekly holiday for the department
     */
    private boolean checkWeeklyHoliday(String departmentId, LocalDate date) {
        try {
            // Find department and check its weekly holidays
            Optional<DepartmentModel> departmentOpt = departmentRepository.findByDepartmentId(departmentId);
            
            if (departmentOpt.isPresent()) {
                DepartmentModel department = departmentOpt.get();
                List<String> weeklyHolidays = department.getWeeklyHolidays();
                
                if (weeklyHolidays != null && !weeklyHolidays.isEmpty()) {
                    String dayOfWeek = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
                    boolean isWeeklyHoliday = weeklyHolidays.contains(dayOfWeek);
                    
                    if (isWeeklyHoliday) {
                        log.info("Date {} is a weekly holiday ({}) for department {} ({})", 
                                 date, dayOfWeek, departmentId, department.getName());
                    }
                    
                    return isWeeklyHoliday;
                } else {
                    log.info("Department {} has no weekly holidays configured", departmentId);
                }
            } else {
                log.warn("Department not found with ID: {}", departmentId);
            }
            
            return false;
        } catch (Exception e) {
            log.error("Error checking weekly holiday for department {} on date {}: {}", 
                     departmentId, date, e.getMessage());
            return false;
        }
    }

    /**
     * Process leave balance based on attendance status
     */
    private void processLeaveBalance(String employeeId, LocalDate date, AttendanceStatus status, 
                                   DateWiseAttendance.EmployeeAttendance employeeAttendance) {
        try {
            float currentLeaveUtilized = employeeAttendance.getLeaveUtilized();
            int year = date.getYear();
            int month = date.getMonthValue();

            switch (status) {
                case ABSENT:
                    processAbsentStatus(employeeId, date, employeeAttendance);
                    break;
                case HALF_DAY:
                    processHalfDayStatus(employeeId, date, employeeAttendance, currentLeaveUtilized);
                    break;
                case PRESENT:
                    processPresentStatus(employeeId, year, month, employeeAttendance, currentLeaveUtilized);
                    break;
            }
        } catch (Exception e) {
            log.error("Error processing leave balance for employee {}: {}", employeeId, e.getMessage());
            throw new DateWiseAttendanceException("Failed to process leave balance", e);
        }
    }

    /**
     * Process absent status - check for approved leaves
     */
    private void processAbsentStatus(String employeeId, LocalDate date, 
                                   DateWiseAttendance.EmployeeAttendance employeeAttendance) {
        try {
            int year = date.getYear();
            int month = date.getMonthValue();
            log.info("Processing absent status for employee {} on date {}", employeeId, date);
            
            // Check if employee has approved leave for this date
            boolean hasApprovedLeave = leaveBalanceService.hasApprovedLeave(employeeId, date);
            
            if (hasApprovedLeave) {
                // Employee has approved leave, set leaveUtilized to 1.0 (full day)
                employeeAttendance.setLeaveUtilized(1.0f);
                updateLeaveBalance(employeeId, year, month, 1.0f, true);
                log.info("Employee {} has approved leave for date {}, set leaveUtilized to 1.0", employeeId, date);
            } else {
                // No approved leave, set leaveUtilized to 0.0
                employeeAttendance.setLeaveUtilized(0.0f);
                log.info("Employee {} has no approved leave for date {}, set leaveUtilized to 0.0", employeeId, date);
            }
            
        } catch (Exception e) {
            log.error("Error processing absent status for employee {}: {}", employeeId, e.getMessage());
        }
    }

    /**
     * Process half-day status
     */
    private void processHalfDayStatus(String employeeId, LocalDate date, 
                                    DateWiseAttendance.EmployeeAttendance employeeAttendance, 
                                    float currentLeaveUtilized) {
        try {
            int year = date.getYear();
            int month = date.getMonthValue();
            log.info("Processing half-day status for employee {} on date {} with current leaveUtilized: {}", 
                     employeeId, date, currentLeaveUtilized);
            
            // Check if employee has approved leave for this date
            boolean hasApprovedLeave = leaveBalanceService.hasApprovedLeave(employeeId, date);
            
            if (currentLeaveUtilized == 0.0f) {
                if (hasApprovedLeave) {
                    // Employee has approved leave, set leaveUtilized to 0.5 (half day)
                    employeeAttendance.setLeaveUtilized(0.5f);
                    updateLeaveBalance(employeeId, year, month, 0.5f, true);
                    log.info("Employee {} has approved leave for date {}, set leaveUtilized to 0.5", employeeId, date);
                } else {
                    // No approved leave, set leaveUtilized to 0.0
                    employeeAttendance.setLeaveUtilized(0.0f);
                    log.info("Employee {} has no approved leave for date {}, set leaveUtilized to 0.0", employeeId, date);
                }
            } else if (currentLeaveUtilized == 1.0f) {
                // Full day leave was utilized, reduce by 0.5
                employeeAttendance.setLeaveUtilized(0.5f);
                updateLeaveBalance(employeeId, year, month, 0.5f, false);
                log.info("Employee {} had full day leave, reduced to 0.5", employeeId);
            }
            // If currentLeaveUtilized is 0.5f, no change needed
            
        } catch (Exception e) {
            log.error("Error processing half-day status for employee {}: {}", employeeId, e.getMessage());
        }
    }

    /**
     * Process present status - reduce leave balance if leave was utilized
     */
    private void processPresentStatus(String employeeId, int year, int month, 
                                    DateWiseAttendance.EmployeeAttendance employeeAttendance, 
                                    float currentLeaveUtilized) {
        try {
            log.info("Processing present status for employee {} in {}-{} with current leaveUtilized: {}", 
                     employeeId, year, month, currentLeaveUtilized);
            
            if (currentLeaveUtilized > 0.0f) {
                // Reduce leave balance by the amount that was utilized
                updateLeaveBalance(employeeId, year, month, currentLeaveUtilized, false);
                employeeAttendance.setLeaveUtilized(0.0f);
            }
            
        } catch (Exception e) {
            log.error("Error processing present status: {}", e.getMessage());
        }
    }

    /**
     * Update leave balance for the employee
     */
    private void updateLeaveBalance(String employeeId, int year, int month, float amount, boolean isAdding) {
        try {
            leaveBalanceService.updateLeaveBalance(employeeId, year, month, amount, isAdding);
        } catch (Exception e) {
            log.error("Error updating leave balance for employee {} in {}-{}: {}", 
                     employeeId, year, month, e.getMessage());
        }
    }

} 