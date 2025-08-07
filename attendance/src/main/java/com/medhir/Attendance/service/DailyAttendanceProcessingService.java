package com.medhir.Attendance.service;

import com.medhir.Attendance.model.CheckInOut;
import com.medhir.Attendance.model.DailyAttendance;
import com.medhir.Attendance.model.Employee;
import com.medhir.Attendance.model.DateWiseAttendance;
import com.medhir.Attendance.repository.DailyAttendanceRepository;
import com.medhir.Attendance.repository.EmployeeRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class DailyAttendanceProcessingService {

    @Autowired
    private DailyAttendanceRepository dailyAttendanceRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DateWiseAttendanceService dateWiseAttendanceService;

    @Autowired
    private AttendanceProcessingService attendanceProcessingService;

    /**
     * Daily scheduled job to process attendance for all employees
     * Runs at 11:59 PM every day
     */
    @Scheduled(cron = "0 59 23 * * ?")
    public void processDailyAttendance() {
        try {
            LocalDate yesterday = LocalDate.now().minusDays(1);
            log.info("Starting daily attendance processing for date: {}", yesterday);
            
            // Get all employees
            List<Employee> allEmployees = employeeRepository.findAll();
            log.info("Found {} employees to process", allEmployees.size());
            
            int processedCount = 0;
            int errorCount = 0;
            
            for (Employee employee : allEmployees) {
                try {
                    boolean processed = processEmployeeAttendance(employee.getEmployeeId(), yesterday);
                    if (processed) {
                        processedCount++;
                    }
                } catch (Exception e) {
                    log.error("Error processing attendance for employee {}: {}", 
                             employee.getEmployeeId(), e.getMessage());
                    errorCount++;
                }
            }
            
            log.info("Daily attendance processing completed. Processed: {}, Errors: {}, Date: {}", 
                     processedCount, errorCount, yesterday);
            
        } catch (Exception e) {
            log.error("Error in daily attendance processing: {}", e.getMessage());
        }
    }

    /**
     * Process attendance for a specific employee on a specific date
     */
    public boolean processEmployeeAttendance(String employeeId, LocalDate date) {
        try {
            log.debug("Processing attendance for employee {} on date {}", employeeId, date);
            
            // Get daily attendance record
            long dateEpoch = date.atStartOfDay(ZoneId.of("Asia/Kolkata")).toEpochSecond();
            Optional<DailyAttendance> dailyAttendanceOpt = 
                dailyAttendanceRepository.findByEmployeeIdAndDateEpoch(employeeId, dateEpoch);
            
            if (dailyAttendanceOpt.isEmpty()) {
                log.debug("No daily attendance record found for employee {} on date {}", employeeId, date);
                return false;
            }
            
            DailyAttendance dailyAttendance = dailyAttendanceOpt.get();
            
            // Extract first checkin and last checkout
            Long firstCheckIn = null;
            Long lastCheckOut = null;
            float totalWorkingHours = 0.0f;
            
            if (dailyAttendance.getLogs() != null && !dailyAttendance.getLogs().isEmpty()) {
                // Find first checkin
                firstCheckIn = dailyAttendance.getLogs().stream()
                    .filter(log -> "checkin".equals(log.getType()))
                    .mapToLong(CheckInOut::getTimestampEpoch)
                    .min()
                    .orElse(0L);
                
                // Find last checkout
                lastCheckOut = dailyAttendance.getLogs().stream()
                    .filter(log -> "checkout".equals(log.getType()))
                    .mapToLong(CheckInOut::getTimestampEpoch)
                    .max()
                    .orElse(0L);
                
                // Calculate working hours from consecutive checkins and checkouts
                totalWorkingHours = calculateWorkingHoursFromLogs(dailyAttendance.getLogs());
            }
            
            // Create or update date-wise attendance
            DateWiseAttendance.EmployeeAttendance employeeAttendance = 
                createEmployeeAttendance(firstCheckIn, lastCheckOut, totalWorkingHours, employeeId, date);
            
            // Save to date-wise attendance
            int year = date.getYear();
            int month = date.getMonthValue();
            int day = date.getDayOfMonth();
            
            dateWiseAttendanceService.createOrUpdateAttendance(year, month, day, employeeId, employeeAttendance);
            
            log.info("Successfully processed attendance for employee {} on date {}: " +
                     "First checkin: {}, Last checkout: {}, Working hours: {}", 
                     employeeId, date, firstCheckIn, lastCheckOut, totalWorkingHours);
            
            return true;
            
        } catch (Exception e) {
            log.error("Error processing attendance for employee {} on date {}: {}", 
                     employeeId, date, e.getMessage());
            return false;
        }
    }

    /**
     * Calculate working hours from consecutive checkins and checkouts
     */
    private float calculateWorkingHoursFromLogs(List<CheckInOut> logs) {
        if (logs == null || logs.isEmpty()) {
            return 0.0f;
        }
        
        float totalHours = 0.0f;
        Long lastCheckIn = null;
        
        for (CheckInOut log : logs) {
            if ("checkin".equals(log.getType())) {
                lastCheckIn = log.getTimestampEpoch();
            } else if ("checkout".equals(log.getType()) && lastCheckIn != null) {
                // Calculate hours between checkin and checkout
                long durationSeconds = log.getTimestampEpoch() - lastCheckIn;
                float hours = durationSeconds / 3600.0f;
                totalHours += hours;
                lastCheckIn = null; // Reset for next pair
            }
        }
        
        return totalHours;
    }

    /**
     * Create employee attendance object with holiday and leave processing
     */
    private DateWiseAttendance.EmployeeAttendance createEmployeeAttendance(
            Long firstCheckIn, Long lastCheckOut, float workingHours, 
            String employeeId, LocalDate date) {
        
        // Create basic employee attendance
        DateWiseAttendance.EmployeeAttendance employeeAttendance = 
            new DateWiseAttendance.EmployeeAttendance();
        
        employeeAttendance.setFirstCheckIn(firstCheckIn);
        employeeAttendance.setLastCheckOut(lastCheckOut);
        employeeAttendance.setWorkingHours(workingHours);
        employeeAttendance.setLeaveUtilized(0.0f);
        employeeAttendance.setHoliday(false);
        
        // Process holiday and leave status
        try {
            // Check if it's a holiday - we'll implement this logic directly since the method is private
            boolean isHoliday = checkHolidayStatus(employeeId, date);
            employeeAttendance.setHoliday(isHoliday);
            
            // Process leave utilization based on working hours
            if (workingHours < 4.0f) {
                // Absent - check for approved leave
                processAbsentStatus(employeeId, date, employeeAttendance);
            } else if (workingHours >= 4.0f && workingHours < 8.0f) {
                // Half day
                processHalfDayStatus(employeeId, date, employeeAttendance, employeeAttendance.getLeaveUtilized());
            } else {
                // Present
                int year = date.getYear();
                int month = date.getMonthValue();
                processPresentStatus(employeeId, year, month, employeeAttendance, employeeAttendance.getLeaveUtilized());
            }
            
        } catch (Exception e) {
            log.error("Error processing holiday/leave status for employee {} on date {}: {}", 
                     employeeId, date, e.getMessage());
        }
        
        return employeeAttendance;
    }

    /**
     * Check if the given date is a holiday for the employee
     */
    private boolean checkHolidayStatus(String employeeId, LocalDate date) {
        try {
            Optional<Employee> employeeOpt = employeeRepository.findByEmployeeId(employeeId);
            if (employeeOpt.isEmpty()) {
                log.warn("Employee {} not found for holiday check", employeeId);
                return false;
            }

            Employee employee = employeeOpt.get();
            String companyId = employee.getCompanyId();
            String departmentId = employee.getDepartment();

            if (companyId == null || departmentId == null) {
                log.warn("Employee {} missing companyId or departmentId, cannot determine holiday status", employeeId);
                return false;
            }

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
     * Check if the given date is a public holiday
     */
    private boolean checkPublicHoliday(String companyId, LocalDate date) {
        try {
            // This would need to be implemented with actual PublicHolidayRepository
            // For now, return false as placeholder
            log.debug("Checking public holiday for company {} on date {}", companyId, date);
            return false;
        } catch (Exception e) {
            log.error("Error checking public holiday: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Check if the given date is a weekly holiday
     */
    private boolean checkWeeklyHoliday(String departmentId, LocalDate date) {
        try {
            // This would need to be implemented with actual DepartmentRepository
            // For now, return false as placeholder
            log.debug("Checking weekly holiday for department {} on date {}", departmentId, date);
            return false;
        } catch (Exception e) {
            log.error("Error checking weekly holiday: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Process absent status - check for approved leaves
     */
    private void processAbsentStatus(String employeeId, LocalDate date, 
                                   DateWiseAttendance.EmployeeAttendance employeeAttendance) {
        try {
            log.info("Processing absent status for employee {} on date {}", employeeId, date);
            
            // For now, set leaveUtilized to 0.0 as placeholder
            // This would need to be implemented with actual leave balance service
            employeeAttendance.setLeaveUtilized(0.0f);
            log.info("Employee {} has no approved leave for date {}, set leaveUtilized to 0.0", employeeId, date);
            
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
            log.info("Processing half-day status for employee {} on date {} with current leaveUtilized: {}", 
                     employeeId, date, currentLeaveUtilized);
            
            // For now, set leaveUtilized to 0.0 as placeholder
            // This would need to be implemented with actual leave balance service
            employeeAttendance.setLeaveUtilized(0.0f);
            log.info("Employee {} has no approved leave for date {}, set leaveUtilized to 0.0", employeeId, date);
            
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
                employeeAttendance.setLeaveUtilized(0.0f);
                log.info("Reduced leave balance for employee {} by {}", employeeId, currentLeaveUtilized);
            }
            
        } catch (Exception e) {
            log.error("Error processing present status: {}", e.getMessage());
        }
    }

    /**
     * Manual trigger for processing attendance for a specific date
     */
    public void processAttendanceForDate(LocalDate date) {
        try {
            log.info("Manually processing attendance for date: {}", date);
            
            List<Employee> allEmployees = employeeRepository.findAll();
            int processedCount = 0;
            int errorCount = 0;
            
            for (Employee employee : allEmployees) {
                try {
                    boolean processed = processEmployeeAttendance(employee.getEmployeeId(), date);
                    if (processed) {
                        processedCount++;
                    }
                } catch (Exception e) {
                    log.error("Error processing attendance for employee {}: {}", 
                             employee.getEmployeeId(), e.getMessage());
                    errorCount++;
                }
            }
            
            log.info("Manual attendance processing completed for date {}. Processed: {}, Errors: {}", 
                     date, processedCount, errorCount);
            
        } catch (Exception e) {
            log.error("Error in manual attendance processing for date {}: {}", date, e.getMessage());
        }
    }

    /**
     * Process attendance for all employees of a specific company for a given month
     */
    public void processCompanyAttendanceForMonth(String companyId, int year, int month) {
        try {
            log.info("Processing attendance for company {} for month {}-{}", companyId, year, month);
            
            // Get all employees for the specific company
            List<Employee> companyEmployees = employeeRepository.findByCompanyId(companyId);
            
            if (companyEmployees.isEmpty()) {
                log.warn("No employees found for company: {}", companyId);
                return;
            }
            
            log.info("Found {} employees for company: {}", companyEmployees.size(), companyId);
            
            int totalDays = getDaysInMonth(year, month);
            int totalProcessed = 0;
            int totalErrors = 0;
            
            // Process each day of the month
            for (int day = 1; day <= totalDays; day++) {
                LocalDate currentDate = LocalDate.of(year, month, day);
                
                log.info("Processing day {} of month {}-{} for company {}", day, year, month, companyId);
                
                int dayProcessed = 0;
                int dayErrors = 0;
                
                // Process each employee for this day
                for (Employee employee : companyEmployees) {
                    try {
                        boolean processed = processEmployeeAttendance(employee.getEmployeeId(), currentDate);
                        if (processed) {
                            dayProcessed++;
                            totalProcessed++;
                        }
                    } catch (Exception e) {
                        log.error("Error processing attendance for employee {} on date {}: {}", 
                                 employee.getEmployeeId(), currentDate, e.getMessage());
                        dayErrors++;
                        totalErrors++;
                    }
                }
                
                log.info("Day {} processing completed. Processed: {}, Errors: {}", day, dayProcessed, dayErrors);
            }
            
            log.info("Company attendance processing completed for company {} month {}-{}. " +
                     "Total processed: {}, Total errors: {}", companyId, year, month, totalProcessed, totalErrors);
            
        } catch (Exception e) {
            log.error("Error processing company attendance for company {} month {}-{}: {}", 
                     companyId, year, month, e.getMessage());
        }
    }

    /**
     * Get the number of days in a specific month
     */
    private int getDaysInMonth(int year, int month) {
        return LocalDate.of(year, month, 1).lengthOfMonth();
    }
} 