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

    @Autowired
    private com.medhir.Attendance.repository.PublicHolidayRepository publicHolidayRepository;

    @Autowired
    private com.medhir.Attendance.repository.DepartmentRepository departmentRepository;

    @Autowired
    private com.medhir.Attendance.repository.LeaveRepository leaveRepository;


    @Scheduled(cron = "0 0 6 * * ?") // Runs every day at 6:00 AM
    public void processDailyAttendance() {
        try {
            LocalDate yesterday = LocalDate.now().minusDays(1);
            log.info("Starting daily attendance processing for date: {}", yesterday);
            
            // Get all employees
            List<Employee> allEmployees = employeeRepository.findAll();
            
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
            log.info("Processing attendance for employee {} on date {}", employeeId, date);
            
            int year = date.getYear();
            int month = date.getMonthValue();
            int day = date.getDayOfMonth();
            
            // First, check if there's already a DateWiseAttendance record for this employee
            Optional<DateWiseAttendance.EmployeeAttendance> existingAttendanceOpt = 
                dateWiseAttendanceService.getEmployeeAttendance(year, month, day, employeeId);
            
            DateWiseAttendance.EmployeeAttendance employeeAttendance;
            
            if (existingAttendanceOpt.isPresent()) {
                // Use existing attendance record
                employeeAttendance = existingAttendanceOpt.get();
                log.info("Found existing attendance record for employee {} on date {}", employeeId, date);
                
                // Check if there are activities - use latest activity hours if available
                if (employeeAttendance.getActivity() != null && !employeeAttendance.getActivity().isEmpty()) {
                    DateWiseAttendance.Activity latestActivity = employeeAttendance.getActivity()
                        .get(employeeAttendance.getActivity().size() - 1);
                    float activityHours = latestActivity.getHours();
                    log.info("Employee {} has activities, using latest activity hours: {}", employeeId, activityHours);
                    
                    // Update working hours from latest activity
                    employeeAttendance.setWorkingHours(activityHours);
                    
                    // Process holiday and leave status based on activity hours
                    processAttendanceStatus(employeeId, date, employeeAttendance, activityHours);
                } else {
                    // No activities, use existing workingHours
                    float existingHours = employeeAttendance.getWorkingHours();
                    log.info("Employee {} has no activities, using existing working hours: {}", employeeId, existingHours);
                    
                    // Process holiday and leave status based on existing hours
                    processAttendanceStatus(employeeId, date, employeeAttendance, existingHours);
                }
            } else {
                // No existing record, create new one from DailyAttendance
                log.info("No existing attendance record found for employee {} on date {}, creating new one", employeeId, date);
                
                // Get daily attendance record
                long dateEpoch = date.atStartOfDay(ZoneId.of("Asia/Kolkata")).toEpochSecond();
                Optional<DailyAttendance> dailyAttendanceOpt = 
                    dailyAttendanceRepository.findByEmployeeIdAndDateEpoch(employeeId, dateEpoch);
                
                Long firstCheckIn = null;
                Long lastCheckOut = null;
                float totalWorkingHours = 0.0f;
                
                if (dailyAttendanceOpt.isPresent()) {
                    DailyAttendance dailyAttendance = dailyAttendanceOpt.get();
                    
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
                }
                
                // Create new employee attendance
                employeeAttendance = createEmployeeAttendance(firstCheckIn, lastCheckOut, totalWorkingHours, employeeId, date);
            }
            
            // Save to date-wise attendance
            dateWiseAttendanceService.createOrUpdateAttendance(year, month, day, employeeId, employeeAttendance);
            
            log.info("Processed attendance for employee {} on date {} - Working hours: {}, Holiday: {}, LeaveUtilized: {}", 
                     employeeId, date, employeeAttendance.getWorkingHours(), employeeAttendance.isHoliday(), employeeAttendance.getLeaveUtilized());
            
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
        processAttendanceStatus(employeeId, date, employeeAttendance, workingHours);
        
        return employeeAttendance;
    }

    /**
     * Process attendance status (holiday and leave utilization) based on working hours
     */
    private void processAttendanceStatus(String employeeId, LocalDate date, 
                                      DateWiseAttendance.EmployeeAttendance employeeAttendance, 
                                      float workingHours) {
        try {
            // Check if it's a holiday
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
            // Find public holidays for the company on the specific date
            List<com.medhir.Attendance.model.PublicHolidayModel> publicHolidays = 
                publicHolidayRepository.findByCompanyIdAndDateBetween(companyId, date, date);
            
            boolean isPublicHoliday = !publicHolidays.isEmpty();
            
            if (isPublicHoliday) {
                log.info("Found public holiday(s) for company {} on date {}: {}", 
                         companyId, date, publicHolidays.stream()
                             .map(com.medhir.Attendance.model.PublicHolidayModel::getHolidayName)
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
     * Check if the given date is a weekly holiday
     */
    private boolean checkWeeklyHoliday(String departmentId, LocalDate date) {
        try {
            // Find department and check its weekly holidays
            Optional<com.medhir.Attendance.model.DepartmentModel> departmentOpt = 
                departmentRepository.findByDepartmentId(departmentId);
            
            if (departmentOpt.isPresent()) {
                com.medhir.Attendance.model.DepartmentModel department = departmentOpt.get();
                List<String> weeklyHolidays = department.getWeeklyHolidays();
                
                if (weeklyHolidays != null && !weeklyHolidays.isEmpty()) {
                    String dayOfWeek = date.getDayOfWeek().getDisplayName(
                        java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);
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
     * Process absent status - check for approved leaves
     */
    private void processAbsentStatus(String employeeId, LocalDate date, 
                                   DateWiseAttendance.EmployeeAttendance employeeAttendance) {
        try {
            // Check for approved leaves on this date
            float leaveUtilized = checkApprovedLeaveForDate(employeeId, date);
            employeeAttendance.setLeaveUtilized(leaveUtilized);
            
        } catch (Exception e) {
            log.error("Error processing absent status for employee {}: {}", employeeId, e.getMessage());
            employeeAttendance.setLeaveUtilized(0.0f);
        }
    }

    /**
     * Process half-day status
     */
    private void processHalfDayStatus(String employeeId, LocalDate date, 
                                    DateWiseAttendance.EmployeeAttendance employeeAttendance, 
                                    float currentLeaveUtilized) {
        try {
            // Check for approved leaves on this date
            float leaveUtilized = checkApprovedLeaveForDate(employeeId, date);
            employeeAttendance.setLeaveUtilized(leaveUtilized);
            
        } catch (Exception e) {
            log.error("Error processing half-day status for employee {}: {}", employeeId, e.getMessage());
            employeeAttendance.setLeaveUtilized(0.0f);
        }
    }

    /**
     * Process present status - reduce leave balance if leave was utilized
     */
    private void processPresentStatus(String employeeId, int year, int month, 
                                    DateWiseAttendance.EmployeeAttendance employeeAttendance, 
                                    float currentLeaveUtilized) {
        try {
            if (currentLeaveUtilized > 0.0f) {
                // Reduce leave balance by the amount that was utilized
                employeeAttendance.setLeaveUtilized(0.0f);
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
     * Only processes dates up to the current date (no future dates)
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
            LocalDate currentDate = LocalDate.now();
            LocalDate targetMonthStart = LocalDate.of(year, month, 1);
            LocalDate targetMonthEnd = LocalDate.of(year, month, totalDays);
            
            // Determine the end date for processing (either current date or end of target month, whichever is earlier)
            LocalDate endDate = currentDate.isBefore(targetMonthEnd) ? currentDate : targetMonthEnd;
            
            // If the target month is in the future, don't process anything
            if (targetMonthStart.isAfter(currentDate)) {
                log.info("Target month {}-{} is in the future. No attendance processing needed.", year, month);
                return;
            }
            
            // Calculate the number of days to process
            int daysToProcess = Math.min(endDate.getDayOfMonth(), totalDays);
            
            log.info("Processing attendance for company {} month {}-{} from day 1 to day {} (up to current date: {})", 
                     companyId, year, month, daysToProcess, endDate);
            
            int totalProcessed = 0;
            int totalErrors = 0;
            
            // Process each day of the month up to the current date
            for (int day = 1; day <= daysToProcess; day++) {
                LocalDate processDate = LocalDate.of(year, month, day);
                
                // Skip future dates
                if (processDate.isAfter(currentDate)) {
                    log.debug("Skipping future date: {}", processDate);
                    continue;
                }
                
                int dayProcessed = 0;
                int dayErrors = 0;
                
                // Process each employee for this day
                for (Employee employee : companyEmployees) {
                    try {
                        boolean processed = processEmployeeAttendance(employee.getEmployeeId(), processDate);
                        if (processed) {
                            dayProcessed++;
                            totalProcessed++;
                        }
                    } catch (Exception e) {
                        log.error("Error processing attendance for employee {} on date {}: {}", 
                                 employee.getEmployeeId(), processDate, e.getMessage());
                        dayErrors++;
                        totalErrors++;
                    }
                }
                
                log.debug("Day {} processing completed. Processed: {}, Errors: {}", day, dayProcessed, dayErrors);
            }
            
            log.info("Company attendance processing completed for company {} month {}-{}. " +
                     "Processed days: 1 to {}, Total processed: {}, Total errors: {}", 
                     companyId, year, month, daysToProcess, totalProcessed, totalErrors);
            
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

    /**
     * Check for approved leave on a specific date and return leave utilization
     */
    private float checkApprovedLeaveForDate(String employeeId, LocalDate date) {
        try {
            // Get all approved leaves for the employee
            List<com.medhir.Attendance.model.LeaveModel> approvedLeaves = 
                leaveRepository.findByEmployeeIdAndStatusApproved(employeeId);
            
            if (approvedLeaves.isEmpty()) {
                return 0.0f;
            }
            
            // Check if any approved leave contains the target date
            for (com.medhir.Attendance.model.LeaveModel leave : approvedLeaves) {
                if (leave.getLeaveDates() != null && leave.getLeaveDates().contains(date)) {
                    // Calculate leave utilization based on shift type
                    float utilization = calculateLeaveUtilization(leave, date);
                    log.info("Employee {} has approved leave {} for date {}, utilization: {}", 
                             employeeId, leave.getLeaveId(), date, utilization);
                    return utilization;
                }
            }
            
            return 0.0f;
            
        } catch (Exception e) {
            log.error("Error checking approved leave for employee {} on date {}: {}", 
                     employeeId, date, e.getMessage());
            return 0.0f;
        }
    }

    /**
     * Calculate leave utilization based on shift type
     */
    private float calculateLeaveUtilization(com.medhir.Attendance.model.LeaveModel leave, LocalDate date) {
        String shiftType = leave.getShiftType();
        
        if ("FULL_DAY".equalsIgnoreCase(shiftType)) {
            return 1.0f; // Full day leave
        } else if ("FIRST_HALF".equalsIgnoreCase(shiftType) || "SECOND_HALF".equalsIgnoreCase(shiftType)) {
            return 0.5f; // Half day leave
        } else {
            log.warn("Unknown shift type {} for leave {}, defaulting to full day", 
                     shiftType, leave.getLeaveId());
            return 1.0f; // Default to full day
        }
    }
} 