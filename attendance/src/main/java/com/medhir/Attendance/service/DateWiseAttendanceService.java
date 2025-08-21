package com.medhir.Attendance.service;

import com.medhir.Attendance.dto.AttendanceStatus;
import com.medhir.Attendance.dto.BulkDateAttendanceRequest;
import com.medhir.Attendance.dto.CompanyMonthlyAttendanceResponse;
import com.medhir.Attendance.dto.ManagerMonthlyAttendanceResponse;
import com.medhir.Attendance.dto.EmployeeMonthlyAttendanceResponse;
import com.medhir.Attendance.exception.DateWiseAttendanceException;
import com.medhir.Attendance.exception.PayrollFreezeException;
import com.medhir.Attendance.model.DepartmentModel;
import com.medhir.Attendance.model.Employee;
import com.medhir.Attendance.model.DateWiseAttendance;
import com.medhir.Attendance.repository.DepartmentRepository;
import com.medhir.Attendance.repository.EmployeeRepository;
import com.medhir.Attendance.repository.DateWiseAttendanceRepository;
import com.medhir.Attendance.util.EpochUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
@Slf4j
public class DateWiseAttendanceService {

    @Autowired
    private DateWiseAttendanceRepository repository;
    
    @Autowired
    private AttendanceProcessingService processingService;
    
    @Autowired
    private EmployeeRepository employeeRepository;
    
    @Autowired
    private DepartmentRepository departmentRepository;
    
    @Autowired
    private PayrollFreezeClientService payrollFreezeClientService;

    /**
     * Create or update attendance for a specific date and employee
     */
    public DateWiseAttendance createOrUpdateAttendance(int year, int month, int day, 
                                                     String employeeId, 
                                                     DateWiseAttendance.EmployeeAttendance attendance) {
        try {
            String id = DateWiseAttendance.generateId(year, month, day);
            
            DateWiseAttendance dateWiseAttendance = repository.findById(id)
                    .orElse(new DateWiseAttendance(id, year, month, day, new HashMap<>()));
            
            // Initialize employeeAttendance map if null
            if (dateWiseAttendance.getEmployeeAttendance() == null) {
                dateWiseAttendance.setEmployeeAttendance(new HashMap<>());
            }
            
            // Update or add employee attendance
            dateWiseAttendance.getEmployeeAttendance().put(employeeId, attendance);
            
            return repository.save(dateWiseAttendance);
        } catch (Exception e) {
            log.error("Error creating/updating attendance for employee {} on date {}-{}-{}: {}", 
                     employeeId, year, month, day, e.getMessage());
            throw new DateWiseAttendanceException("Failed to create/update attendance", e);
        }
    }

    /**
     * Get attendance for a specific date
     */
    public Optional<DateWiseAttendance> getAttendanceByDate(int year, int month, int day) {
        try {
            return repository.findByYearAndMonthAndDay(year, month, day);
        } catch (Exception e) {
            log.error("Error fetching attendance for date {}-{}-{}: {}", year, month, day, e.getMessage());
            throw new DateWiseAttendanceException("Failed to fetch attendance data", e);
        }
    }

    /**
     * Get attendance for a specific employee on a specific date
     */
    public Optional<DateWiseAttendance.EmployeeAttendance> getEmployeeAttendance(int year, int month, int day, String employeeId) {
        try {
            Optional<DateWiseAttendance> dateWiseAttendance = repository.findByYearAndMonthAndDay(year, month, day);
            if (dateWiseAttendance.isPresent() && dateWiseAttendance.get().getEmployeeAttendance() != null) {
                DateWiseAttendance.EmployeeAttendance employeeAttendance = 
                    dateWiseAttendance.get().getEmployeeAttendance().get(employeeId);
                return Optional.ofNullable(employeeAttendance);
            }
            return Optional.empty();
        } catch (Exception e) {
            log.error("Error fetching attendance for employee {} on date {}-{}-{}: {}", 
                     employeeId, year, month, day, e.getMessage());
            throw new DateWiseAttendanceException("Failed to fetch employee attendance", e);
        }
    }

    /**
     * Get monthly attendance for a specific employee
     */
    public List<DateWiseAttendance> getEmployeeMonthlyAttendance(int year, int month, String employeeId) {
        try {
            List<DateWiseAttendance> monthlyAttendance = repository.findByYearAndMonth(year, month);
            return monthlyAttendance.stream()
                    .filter(attendance -> attendance.getEmployeeAttendance() != null && 
                            attendance.getEmployeeAttendance().containsKey(employeeId))
                    .collect(java.util.stream.Collectors.toList());
        } catch (Exception e) {
            log.error("Error fetching monthly attendance for employee {} in {}-{}: {}", 
                     employeeId, year, month, e.getMessage());
            throw new DateWiseAttendanceException("Failed to fetch monthly attendance", e);
        }
    }

    /**
     * Update employee check-in
     */
    public DateWiseAttendance updateEmployeeCheckIn(int year, int month, int day, String employeeId, 
                                                  String updatedBy, Long checkInTimeEpoch) {
        try {
            String id = DateWiseAttendance.generateId(year, month, day);
            
            DateWiseAttendance dateWiseAttendance = repository.findById(id)
                    .orElse(new DateWiseAttendance(id, year, month, day, new HashMap<>()));
            
            if (dateWiseAttendance.getEmployeeAttendance() == null) {
                dateWiseAttendance.setEmployeeAttendance(new HashMap<>());
            }
            
            DateWiseAttendance.EmployeeAttendance employeeAttendance = 
                dateWiseAttendance.getEmployeeAttendance().get(employeeId);
            
            if (employeeAttendance == null) {
                employeeAttendance = new DateWiseAttendance.EmployeeAttendance();
                employeeAttendance.setActivity(new ArrayList<>());
            }
            
            // Update first check-in if it's null or if this is an earlier check-in
            if (employeeAttendance.getFirstCheckIn() == null || 
                checkInTimeEpoch < employeeAttendance.getFirstCheckIn()) {
                employeeAttendance.setFirstCheckIn(checkInTimeEpoch);
            }
            
            // Add activity
            DateWiseAttendance.Activity activity = new DateWiseAttendance.Activity();
            activity.setUpdatedBy(updatedBy);
            activity.setUpdatedAt(EpochUtil.currentEpochSeconds());
            activity.setType("checkin");
            activity.setHours(0); // Will be calculated later
            
            if (employeeAttendance.getActivity() == null) {
                employeeAttendance.setActivity(new ArrayList<>());
            }
            employeeAttendance.getActivity().add(activity);
            
            dateWiseAttendance.getEmployeeAttendance().put(employeeId, employeeAttendance);
            
            return repository.save(dateWiseAttendance);
        } catch (Exception e) {
            log.error("Error updating check-in for employee {}: {}", employeeId, e.getMessage());
            throw new DateWiseAttendanceException("Failed to update check-in", e);
        }
    }

    /**
     * Update employee check-out
     */
    public DateWiseAttendance updateEmployeeCheckOut(int year, int month, int day, String employeeId, 
                                                   String updatedBy, Long checkOutTimeEpoch) {
        try {
            String id = DateWiseAttendance.generateId(year, month, day);
            
            DateWiseAttendance dateWiseAttendance = repository.findById(id)
                    .orElse(new DateWiseAttendance(id, year, month, day, new HashMap<>()));
            
            if (dateWiseAttendance.getEmployeeAttendance() == null) {
                dateWiseAttendance.setEmployeeAttendance(new HashMap<>());
            }
            
            DateWiseAttendance.EmployeeAttendance employeeAttendance = 
                dateWiseAttendance.getEmployeeAttendance().get(employeeId);
            
            if (employeeAttendance == null) {
                employeeAttendance = new DateWiseAttendance.EmployeeAttendance();
                employeeAttendance.setActivity(new ArrayList<>());
            }
            
            // Update last check-out
            employeeAttendance.setLastCheckOut(checkOutTimeEpoch);
            
            // Calculate working hours if both check-in and check-out are available
            if (employeeAttendance.getFirstCheckIn() != null && checkOutTimeEpoch != null) {
                float workingHours = (checkOutTimeEpoch - employeeAttendance.getFirstCheckIn()) / 3600.0f;
                employeeAttendance.setWorkingHours(workingHours);
            }
            
            // Add activity
            DateWiseAttendance.Activity activity = new DateWiseAttendance.Activity();
            activity.setUpdatedBy(updatedBy);
            activity.setUpdatedAt(EpochUtil.currentEpochSeconds());
            activity.setType("checkout");
            activity.setHours(employeeAttendance.getWorkingHours());
            
            if (employeeAttendance.getActivity() == null) {
                employeeAttendance.setActivity(new ArrayList<>());
            }
            employeeAttendance.getActivity().add(activity);
            
            dateWiseAttendance.getEmployeeAttendance().put(employeeId, employeeAttendance);
            
            return repository.save(dateWiseAttendance);
        } catch (Exception e) {
            log.error("Error updating check-out for employee {}: {}", employeeId, e.getMessage());
            throw new DateWiseAttendanceException("Failed to update check-out", e);
        }
    }

    /**
     * Manual attendance update - don't update working hours in actual, only store in activity
     */
    public DateWiseAttendance updateManualAttendance(int year, int month, int day, String employeeId, 
                                                   String updatedBy, float hours) {
        try {
            String id = DateWiseAttendance.generateId(year, month, day);
            
            DateWiseAttendance dateWiseAttendance = repository.findById(id)
                    .orElse(new DateWiseAttendance(id, year, month, day, new HashMap<>()));
            
            if (dateWiseAttendance.getEmployeeAttendance() == null) {
                dateWiseAttendance.setEmployeeAttendance(new HashMap<>());
            }
            
            DateWiseAttendance.EmployeeAttendance employeeAttendance = 
                dateWiseAttendance.getEmployeeAttendance().get(employeeId);
            
            if (employeeAttendance == null) {
                employeeAttendance = new DateWiseAttendance.EmployeeAttendance();
                employeeAttendance.setActivity(new ArrayList<>());
            }
            
            // Process attendance (holiday and leave balance logic)
            LocalDate date = LocalDate.of(year, month, day);
            AttendanceStatus status = getStatusFromHours(hours);
            processingService.processManualAttendance(employeeAttendance, employeeId, date, status, updatedBy);
            
            // Add activity with the hours
            DateWiseAttendance.Activity activity = new DateWiseAttendance.Activity();
            activity.setUpdatedBy(updatedBy);
            activity.setUpdatedAt(EpochUtil.currentEpochSeconds());
            activity.setType("manual");
            activity.setHours(hours);
            
            if (employeeAttendance.getActivity() == null) {
                employeeAttendance.setActivity(new ArrayList<>());
            }
            employeeAttendance.getActivity().add(activity);
            
            dateWiseAttendance.getEmployeeAttendance().put(employeeId, employeeAttendance);
            
            return repository.save(dateWiseAttendance);
        } catch (Exception e) {
            log.error("Error updating manual attendance for employee {}: {}", employeeId, e.getMessage());
            throw new DateWiseAttendanceException("Failed to update manual attendance", e);
        }
    }

    /**
     * Regularization attendance update - don't update working hours in actual, only store in activity
     */
    public DateWiseAttendance updateRegularizationAttendance(int year, int month, int day, String employeeId, 
                                                           String updatedBy, float hours, boolean isHoliday, float leaveUtilized) {
        try {
            String id = DateWiseAttendance.generateId(year, month, day);
            
            DateWiseAttendance dateWiseAttendance = repository.findById(id)
                    .orElse(new DateWiseAttendance(id, year, month, day, new HashMap<>()));
            
            if (dateWiseAttendance.getEmployeeAttendance() == null) {
                dateWiseAttendance.setEmployeeAttendance(new HashMap<>());
            }
            
            DateWiseAttendance.EmployeeAttendance employeeAttendance = 
                dateWiseAttendance.getEmployeeAttendance().get(employeeId);
            
            if (employeeAttendance == null) {
                employeeAttendance = new DateWiseAttendance.EmployeeAttendance();
                employeeAttendance.setActivity(new ArrayList<>());
            }
            
            // Process attendance (holiday and leave balance logic)
            LocalDate date = LocalDate.of(year, month, day);
            AttendanceStatus status = getStatusFromHours(hours);
            processingService.processManualAttendance(employeeAttendance, employeeId, date, status, updatedBy);
            
            // Override with provided values for regularization
            employeeAttendance.setHoliday(isHoliday);
            employeeAttendance.setLeaveUtilized(leaveUtilized);
            
            // Add activity with the hours
            DateWiseAttendance.Activity activity = new DateWiseAttendance.Activity();
            activity.setUpdatedBy(updatedBy);
            activity.setUpdatedAt(EpochUtil.currentEpochSeconds());
            activity.setType("regularization");
            activity.setHours(hours);
            
            if (employeeAttendance.getActivity() == null) {
                employeeAttendance.setActivity(new ArrayList<>());
            }
            employeeAttendance.getActivity().add(activity);
            
            dateWiseAttendance.getEmployeeAttendance().put(employeeId, employeeAttendance);
            
            return repository.save(dateWiseAttendance);
        } catch (Exception e) {
            log.error("Error updating regularization for employee {}: {}", employeeId, e.getMessage());
            throw new DateWiseAttendanceException("Failed to update regularization", e);
        }
    }

    /**
     * Delete attendance for a specific date and employee
     */
    public boolean deleteEmployeeAttendance(int year, int month, int day, String employeeId) {
        try {
            Optional<DateWiseAttendance> dateWiseAttendance = repository.findByYearAndMonthAndDay(year, month, day);
            if (dateWiseAttendance.isPresent() && dateWiseAttendance.get().getEmployeeAttendance() != null) {
                dateWiseAttendance.get().getEmployeeAttendance().remove(employeeId);
                repository.save(dateWiseAttendance.get());
                return true;
            }
            return false;
        } catch (Exception e) {
            log.error("Error deleting attendance for employee {} on date {}-{}-{}: {}", 
                     employeeId, year, month, day, e.getMessage());
            throw new DateWiseAttendanceException("Failed to delete attendance", e);
        }
    }

    /**
     * Get all attendance records for a month
     */
    public List<DateWiseAttendance> getMonthlyAttendance(int year, int month) {
        try {
            return repository.findByYearAndMonth(year, month);
        } catch (Exception e) {
            log.error("Error fetching monthly attendance for {}-{}: {}", year, month, e.getMessage());
            throw new DateWiseAttendanceException("Failed to fetch monthly attendance", e);
        }
    }

    /**
     * Get attendance statistics for a month
     */
    public Map<String, Object> getMonthlyAttendanceStats(int year, int month) {
        try {
            List<DateWiseAttendance> monthlyAttendance = repository.findByYearAndMonth(year, month);
            
            Map<String, Object> stats = new HashMap<>();
            Map<String, Integer> employeeStats = new HashMap<>();
            int totalDays = 0;
            int totalHolidays = 0;
            float totalLeaveUtilized = 0.0f;
            
            for (DateWiseAttendance attendance : monthlyAttendance) {
                totalDays++;
                
                if (attendance.getEmployeeAttendance() != null) {
                    for (Map.Entry<String, DateWiseAttendance.EmployeeAttendance> entry : 
                         attendance.getEmployeeAttendance().entrySet()) {
                        String employeeId = entry.getKey();
                        DateWiseAttendance.EmployeeAttendance empAttendance = entry.getValue();
                        
                        if (empAttendance.isHoliday()) {
                            totalHolidays++;
                        }
                        totalLeaveUtilized += empAttendance.getLeaveUtilized();
                        
                        // Count employee attendance
                        employeeStats.put(employeeId, employeeStats.getOrDefault(employeeId, 0) + 1);
                    }
                }
            }
            
            stats.put("totalDays", totalDays);
            stats.put("totalHolidays", totalHolidays);
            stats.put("totalLeaveUtilized", totalLeaveUtilized);
            stats.put("employeeStats", employeeStats);
            
            return stats;
        } catch (Exception e) {
            log.error("Error fetching monthly stats for {}-{}: {}", year, month, e.getMessage());
            throw new DateWiseAttendanceException("Failed to fetch monthly statistics", e);
        }
    }

    /**
     * Bulk update attendance for multiple employees on a specific date
     */
    public DateWiseAttendance updateBulkDateAttendance(String date, List<BulkDateAttendanceRequest.EmployeeStatus> employeeStatuses, String updatedBy) {
        try {
            LocalDate localDate = LocalDate.parse(date);
            int year = localDate.getYear();
            int month = localDate.getMonthValue();
            int day = localDate.getDayOfMonth();
            
            // Get company ID from the updatedBy user
            String companyId = getCompanyIdFromUser(updatedBy);
            if (companyId == null) {
                throw new DateWiseAttendanceException("Cannot determine company ID for user: " + updatedBy);
            }
            
            // Check payroll freeze status
            payrollFreezeClientService.checkPayrollFreezeStatus(companyId, year, month);
            
            String id = DateWiseAttendance.generateId(year, month, day);
            
            DateWiseAttendance dateWiseAttendance = repository.findById(id)
                    .orElse(new DateWiseAttendance(id, year, month, day, new HashMap<>()));
            
            if (dateWiseAttendance.getEmployeeAttendance() == null) {
                dateWiseAttendance.setEmployeeAttendance(new HashMap<>());
            }
            
            for (BulkDateAttendanceRequest.EmployeeStatus employeeStatus : employeeStatuses) {
                String employeeId = employeeStatus.getEmployeeId();
                String statusCode = employeeStatus.getStatusCode();
                
                // Validate status code
                AttendanceStatus status = AttendanceStatus.fromCode(statusCode);
                
                DateWiseAttendance.EmployeeAttendance employeeAttendance = 
                    dateWiseAttendance.getEmployeeAttendance().get(employeeId);
                
                if (employeeAttendance == null) {
                    employeeAttendance = new DateWiseAttendance.EmployeeAttendance();
                    employeeAttendance.setActivity(new ArrayList<>());
                }
                
                // Process attendance (holiday and leave balance logic)
                processingService.processManualAttendance(employeeAttendance, employeeId, localDate, status, updatedBy);
                
                // Add activity with the hours based on status
                DateWiseAttendance.Activity activity = new DateWiseAttendance.Activity();
                activity.setUpdatedBy(updatedBy);
                activity.setUpdatedAt(EpochUtil.currentEpochSeconds());
                activity.setType("manual");
                activity.setHours(status.getWorkingHours());
                
                if (employeeAttendance.getActivity() == null) {
                    employeeAttendance.setActivity(new ArrayList<>());
                }
                employeeAttendance.getActivity().add(activity);
                
                dateWiseAttendance.getEmployeeAttendance().put(employeeId, employeeAttendance);
            }
            
            return repository.save(dateWiseAttendance);
        } catch (PayrollFreezeException e) {
            log.error("Payroll freeze validation failed for date {}: {}", date, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error updating bulk date attendance for date {}: {}", date, e.getMessage());
            throw new DateWiseAttendanceException("Failed to update bulk date attendance", e);
        }
    }

    /**
     * Bulk update attendance for a single employee across multiple dates
     */
    public List<DateWiseAttendance> updateBulkEmployeeAttendance(String employeeId, Map<String, String> dateStatusMap, String updatedBy) {
        try {
            List<DateWiseAttendance> updatedAttendances = new ArrayList<>();
            
            // Get company ID from the updatedBy user
            String companyId = getCompanyIdFromUser(updatedBy);
            if (companyId == null) {
                throw new DateWiseAttendanceException("Cannot determine company ID for user: " + updatedBy);
            }
            
            // Collect all dates for validation
            List<LocalDate> targetDates = new ArrayList<>();
            for (String date : dateStatusMap.keySet()) {
                targetDates.add(LocalDate.parse(date));
            }
            
            // Check payroll freeze status for all dates
            if (!targetDates.isEmpty()) {
                // Get the first date to check freeze status (assuming all dates are in the same month)
                LocalDate firstDate = targetDates.get(0);
                int year = firstDate.getYear();
                int month = firstDate.getMonthValue();
                
                payrollFreezeClientService.checkPayrollFreezeStatus(companyId, year, month);
            }
            
            for (Map.Entry<String, String> entry : dateStatusMap.entrySet()) {
                String date = entry.getKey();
                String statusCode = entry.getValue();
                
                LocalDate localDate = LocalDate.parse(date);
                int year = localDate.getYear();
                int month = localDate.getMonthValue();
                int day = localDate.getDayOfMonth();
                
                // Validate status code
                AttendanceStatus status = AttendanceStatus.fromCode(statusCode);
                
                String id = DateWiseAttendance.generateId(year, month, day);
                
                DateWiseAttendance dateWiseAttendance = repository.findById(id)
                        .orElse(new DateWiseAttendance(id, year, month, day, new HashMap<>()));
                
                if (dateWiseAttendance.getEmployeeAttendance() == null) {
                    dateWiseAttendance.setEmployeeAttendance(new HashMap<>());
                }
                
                DateWiseAttendance.EmployeeAttendance employeeAttendance = 
                    dateWiseAttendance.getEmployeeAttendance().get(employeeId);
                
                if (employeeAttendance == null) {
                    employeeAttendance = new DateWiseAttendance.EmployeeAttendance();
                    employeeAttendance.setActivity(new ArrayList<>());
                }
                
                // Process attendance (holiday and leave balance logic)
                processingService.processManualAttendance(employeeAttendance, employeeId, localDate, status, updatedBy);
                
                // Add activity with the hours based on status
                DateWiseAttendance.Activity activity = new DateWiseAttendance.Activity();
                activity.setUpdatedBy(updatedBy);
                activity.setUpdatedAt(EpochUtil.currentEpochSeconds());
                activity.setType("manual");
                activity.setHours(status.getWorkingHours());
                
                if (employeeAttendance.getActivity() == null) {
                    employeeAttendance.setActivity(new ArrayList<>());
                }
                employeeAttendance.getActivity().add(activity);
                
                dateWiseAttendance.getEmployeeAttendance().put(employeeId, employeeAttendance);
                
                updatedAttendances.add(repository.save(dateWiseAttendance));
            }
            
            return updatedAttendances;
        } catch (PayrollFreezeException e) {
            log.error("Payroll freeze validation failed for employee {}: {}", employeeId, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error updating bulk employee attendance for employee {}: {}", employeeId, e.getMessage());
            throw new DateWiseAttendanceException("Failed to update bulk employee attendance", e);
        }
    }

    /**
     * Helper method to convert hours to attendance status
     */
    private AttendanceStatus getStatusFromHours(float hours) {
        if (hours == 8.0f) {
            return AttendanceStatus.PRESENT;
        } else if (hours == 4.0f) {
            return AttendanceStatus.HALF_DAY;
        } else {
            return AttendanceStatus.ABSENT;
        }
    }

    /**
     * Get employee monthly attendance with status codes (only actual records up to current date)
     */
    public EmployeeMonthlyAttendanceResponse getEmployeeMonthlyAttendance(String employeeId, int year, int month) {
        try {
            // Get all attendance records for the month
            List<DateWiseAttendance> monthlyAttendance = repository.findByYearAndMonth(year, month);
            
            Map<String, EmployeeMonthlyAttendanceResponse.DayAttendanceStatus> days = new HashMap<>();
            Map<String, Double> statusCounts = new HashMap<>();
            
            // Initialize status counts
            statusCounts.put("P", 0.0);
            statusCounts.put("L", 0.0);
            statusCounts.put("P/A", 0.0);
            statusCounts.put("A", 0.0);
            statusCounts.put("P/L", 0.0);
            statusCounts.put("H", 0.0);
            statusCounts.put("NA", 0.0);
            
            // Get current date to limit the response
            LocalDate currentDate = LocalDate.now();
            LocalDate targetMonth = LocalDate.of(year, month, 1);
            
            // Only process if the month is current or past
            if (targetMonth.isAfter(currentDate.withDayOfMonth(1))) {
                log.info("Requested month {}-{} is in the future, returning empty response", year, month);
                return new EmployeeMonthlyAttendanceResponse(statusCounts, days);
            }
            
            // Get the last day to process (either end of month or current date)
            int lastDayToProcess = Math.min(
                java.time.YearMonth.of(year, month).lengthOfMonth(),
                currentDate.getMonthValue() == month && currentDate.getYear() == year ? currentDate.getDayOfMonth() : 31
            );
            
            log.info("Processing attendance for employee {} in {}-{} up to day {}", 
                     employeeId, year, month, lastDayToProcess);
            
            // Process all days up to lastDayToProcess
            for (int day = 1; day <= lastDayToProcess; day++) {
                final int currentDay = day; // Make effectively final for lambda
                LocalDate dayDate = LocalDate.of(year, month, day);
                String dayStr = String.valueOf(day);
                
                // First check if date is before joining date
                if (isBeforeJoiningDate(employeeId, dayDate)) {
                    String statusCode = "NA";
                    days.put(dayStr, new EmployeeMonthlyAttendanceResponse.DayAttendanceStatus(statusCode));
                    statusCounts.put(statusCode, statusCounts.get(statusCode) + 1.0);
                    log.debug("Day {} is before joining date for employee {}, status: NA", day, employeeId);
                } else {
                    // Find attendance record for this day
                    DateWiseAttendance dayAttendance = monthlyAttendance.stream()
                        .filter(attendance -> attendance.getDay() == currentDay)
                        .findFirst()
                        .orElse(null);
                    
                    // Only add status if attendance record exists
                    if (dayAttendance != null && dayAttendance.getEmployeeAttendance() != null && 
                        dayAttendance.getEmployeeAttendance().containsKey(employeeId)) {
                        
                        String statusCode = determineDayStatus(dayAttendance, employeeId, year, month, day);
                        days.put(dayStr, new EmployeeMonthlyAttendanceResponse.DayAttendanceStatus(statusCode));
                        statusCounts.put(statusCode, statusCounts.get(statusCode) + 1.0);
                        log.debug("Day {} for employee {} has status: {}", day, employeeId, statusCode);
                    } else {
                        log.debug("Day {} for employee {} has no attendance record, not returning status", day, employeeId);
                    }
                }
            }
            
            log.info("Returning attendance for {} days for employee {} in {}-{}", 
                     days.size(), employeeId, year, month);
            
            return new EmployeeMonthlyAttendanceResponse(statusCounts, days);
            
        } catch (Exception e) {
            log.error("Error getting monthly attendance for employee {} in {}-{}: {}", 
                     employeeId, year, month, e.getMessage());
            throw new DateWiseAttendanceException("Failed to get monthly attendance", e);
        }
    }

    /**
     * Get company monthly attendance for HR
     */
    public CompanyMonthlyAttendanceResponse getCompanyMonthlyAttendance(String companyId, int year, int month) {
        try {
            // Get all employees for the company
            List<Employee> companyEmployees = employeeRepository.findByCompanyId(companyId);
            
            if (companyEmployees.isEmpty()) {
                log.info("No employees found for company {}", companyId);
                return new CompanyMonthlyAttendanceResponse(new ArrayList<>());
            }
            
            // Get all attendance records for the month
            List<DateWiseAttendance> monthlyAttendance = repository.findByYearAndMonth(year, month);
            
            // Get current date to limit the response
            LocalDate currentDate = LocalDate.now();
            LocalDate targetMonth = LocalDate.of(year, month, 1);
            
            // Only process if the month is current or past
            if (targetMonth.isAfter(currentDate.withDayOfMonth(1))) {
                log.info("Requested month {}-{} is in the future, returning empty response", year, month);
                return new CompanyMonthlyAttendanceResponse(new ArrayList<>());
            }
            
            // Get the last day to process (either end of month or current date)
            int lastDayToProcess = Math.min(
                java.time.YearMonth.of(year, month).lengthOfMonth(),
                currentDate.getMonthValue() == month && currentDate.getYear() == year ? currentDate.getDayOfMonth() : 31
            );
            
            log.info("Processing company attendance for {} employees in {}-{} up to day {}", 
                     companyEmployees.size(), year, month, lastDayToProcess);
            
            List<CompanyMonthlyAttendanceResponse.EmployeeMonthlyAttendance> employeeAttendances = new ArrayList<>();
            
            for (Employee employee : companyEmployees) {
                String employeeId = employee.getEmployeeId();
                Map<String, CompanyMonthlyAttendanceResponse.DayAttendanceStatus> days = new HashMap<>();
                int paidDays = 0;
                
                // Process all days up to lastDayToProcess for this employee
                for (int day = 1; day <= lastDayToProcess; day++) {
                    final int currentDay = day; // Make effectively final for lambda
                    LocalDate dayDate = LocalDate.of(year, month, day);
                    String dayStr = String.valueOf(day);
                    
                    // First check if date is before joining date
                    if (isBeforeJoiningDate(employeeId, dayDate)) {
                        String statusCode = "NA";
                        CompanyMonthlyAttendanceResponse.DayAttendanceStatus dayStatus = 
                            new CompanyMonthlyAttendanceResponse.DayAttendanceStatus(statusCode);
                        days.put(dayStr, dayStatus);
                        log.debug("Day {} is before joining date for employee {}, status: NA", day, employeeId);
                    } else {
                        // Find attendance record for this day
                        DateWiseAttendance dayAttendance = monthlyAttendance.stream()
                            .filter(attendance -> attendance.getDay() == currentDay)
                            .findFirst()
                            .orElse(null);
                        
                        // Only add status if attendance record exists
                        if (dayAttendance != null && dayAttendance.getEmployeeAttendance() != null && 
                            dayAttendance.getEmployeeAttendance().containsKey(employeeId)) {
                            
                            String statusCode = determineDayStatus(dayAttendance, employeeId, year, month, day);
                            CompanyMonthlyAttendanceResponse.DayAttendanceStatus dayStatus = 
                                new CompanyMonthlyAttendanceResponse.DayAttendanceStatus(statusCode);
                            days.put(dayStr, dayStatus);
                            
                            // Count paid days (P, P/A, P/L, L, H) - NA is not paid
                            if ("P".equals(statusCode) || "P/A".equals(statusCode) || 
                                "P/L".equals(statusCode) || "L".equals(statusCode) || "H".equals(statusCode)) {
                                paidDays++;
                            }
                            
                            log.debug("Added attendance for employee {} day {} with status {}", employeeId, day, statusCode);
                        } else {
                            log.debug("Day {} for employee {} has no attendance record, not returning status", day, employeeId);
                        }
                    }
                }
                
                // Get employee details for name and department
                String employeeName = "";
                String departmentName = "";
                
                Optional<Employee> employeeOpt = employeeRepository.findByEmployeeId(employeeId);
                if (employeeOpt.isPresent()) {
                    Employee employeeDetails = employeeOpt.get();
                    employeeName = employeeDetails.getName() != null ? employeeDetails.getName() : "";
                    
                    // Get department name
                    if (employeeDetails.getDepartment() != null) {
                        Optional<DepartmentModel> deptOpt = departmentRepository.findByDepartmentId(employeeDetails.getDepartment());
                        if (deptOpt.isPresent()) {
                            departmentName = deptOpt.get().getName() != null ? deptOpt.get().getName() : "";
                        }
                    }
                }
                
                // Create employee monthly attendance
                CompanyMonthlyAttendanceResponse.EmployeeMonthlyAttendance employeeAttendance = 
                    new CompanyMonthlyAttendanceResponse.EmployeeMonthlyAttendance(employeeId, employeeName, departmentName, paidDays, days);
                
                employeeAttendances.add(employeeAttendance);
                
                log.info("Processed employee {} with {} attendance days and {} paid days", 
                         employeeId, days.size(), paidDays);
            }
            
            log.info("Returning company attendance for {} employees in {}-{}", 
                     employeeAttendances.size(), year, month);
            
            return new CompanyMonthlyAttendanceResponse(employeeAttendances);
            
        } catch (Exception e) {
            log.error("Error getting company monthly attendance for company {} in {}-{}: {}", 
                     companyId, year, month, e.getMessage());
            throw new DateWiseAttendanceException("Failed to get company monthly attendance", e);
        }
    }

    /**
     * Get manager's team monthly attendance
     */
    public ManagerMonthlyAttendanceResponse getManagerMonthlyAttendance(String managerId, int year, int month) {
        try {
            // Get manager details
            Optional<Employee> managerOpt = employeeRepository.findByEmployeeId(managerId);
            
            if (managerOpt.isEmpty()) {
                log.warn("Manager with ID {} not found", managerId);
                return new ManagerMonthlyAttendanceResponse(new ArrayList<>());
            }
            
            Employee manager = managerOpt.get();
            List<String> teamEmployeeIds = manager.getAssignTo();
            
            if (teamEmployeeIds == null || teamEmployeeIds.isEmpty()) {
                log.info("Manager {} has no team members assigned", managerId);
                return new ManagerMonthlyAttendanceResponse(new ArrayList<>());
            }
            
            log.info("Manager {} has {} team members: {}", managerId, teamEmployeeIds.size(), teamEmployeeIds);
            
            // Get all attendance records for the month
            List<DateWiseAttendance> monthlyAttendance = repository.findByYearAndMonth(year, month);
            
            // Get current date to limit the response
            LocalDate currentDate = LocalDate.now();
            LocalDate targetMonth = LocalDate.of(year, month, 1);
            
            // Only process if the month is current or past
            if (targetMonth.isAfter(currentDate.withDayOfMonth(1))) {
                log.info("Requested month {}-{} is in the future, returning empty response", year, month);
                return new ManagerMonthlyAttendanceResponse(new ArrayList<>());
            }
            
            // Get the last day to process (either end of month or current date)
            int lastDayToProcess = Math.min(
                java.time.YearMonth.of(year, month).lengthOfMonth(),
                currentDate.getMonthValue() == month && currentDate.getYear() == year ? currentDate.getDayOfMonth() : 31
            );
            
            log.info("Processing manager attendance for {} team members in {}-{} up to day {}", 
                     teamEmployeeIds.size(), year, month, lastDayToProcess);
            
            List<ManagerMonthlyAttendanceResponse.EmployeeMonthlyAttendance> employeeAttendances = new ArrayList<>();
            
            for (String employeeId : teamEmployeeIds) {
                Map<String, ManagerMonthlyAttendanceResponse.DayAttendanceStatus> days = new HashMap<>();
                int paidDays = 0;
                
                // Process all days up to lastDayToProcess for this employee
                for (int day = 1; day <= lastDayToProcess; day++) {
                    final int currentDay = day; // Make effectively final for lambda
                    LocalDate dayDate = LocalDate.of(year, month, day);
                    String dayStr = String.valueOf(day);
                    
                    // First check if date is before joining date
                    if (isBeforeJoiningDate(employeeId, dayDate)) {
                        String statusCode = "NA";
                        ManagerMonthlyAttendanceResponse.DayAttendanceStatus dayStatus = 
                            new ManagerMonthlyAttendanceResponse.DayAttendanceStatus(statusCode);
                        days.put(dayStr, dayStatus);
                        log.debug("Day {} is before joining date for employee {}, status: NA", day, employeeId);
                    } else {
                        // Find attendance record for this day
                        DateWiseAttendance dayAttendance = monthlyAttendance.stream()
                            .filter(attendance -> attendance.getDay() == currentDay)
                            .findFirst()
                            .orElse(null);
                        
                        // Only add status if attendance record exists
                        if (dayAttendance != null && dayAttendance.getEmployeeAttendance() != null && 
                            dayAttendance.getEmployeeAttendance().containsKey(employeeId)) {
                            
                            String statusCode = determineDayStatus(dayAttendance, employeeId, year, month, day);
                            ManagerMonthlyAttendanceResponse.DayAttendanceStatus dayStatus = 
                                new ManagerMonthlyAttendanceResponse.DayAttendanceStatus(statusCode);
                            days.put(dayStr, dayStatus);
                            
                            // Count paid days (P, P/A, P/L, L, H) - NA is not paid
                            if ("P".equals(statusCode) || "P/A".equals(statusCode) || 
                                "P/L".equals(statusCode) || "L".equals(statusCode) || "H".equals(statusCode)) {
                                paidDays++;
                            }
                            
                            log.debug("Added attendance for employee {} day {} with status {}", employeeId, day, statusCode);
                        } else {
                            log.debug("Day {} for employee {} has no attendance record, not returning status", day, employeeId);
                        }
                    }
                }
                
                // Get employee details for name and department
                String employeeName = "";
                String departmentName = "";
                
                Optional<Employee> employeeOpt = employeeRepository.findByEmployeeId(employeeId);
                if (employeeOpt.isPresent()) {
                    Employee employeeDetails = employeeOpt.get();
                    employeeName = employeeDetails.getName() != null ? employeeDetails.getName() : "";
                    
                    // Get department name
                    if (employeeDetails.getDepartment() != null) {
                        Optional<DepartmentModel> deptOpt = departmentRepository.findByDepartmentId(employeeDetails.getDepartment());
                        if (deptOpt.isPresent()) {
                            departmentName = deptOpt.get().getName() != null ? deptOpt.get().getName() : "";
                        }
                    }
                }
                
                // Create employee monthly attendance
                ManagerMonthlyAttendanceResponse.EmployeeMonthlyAttendance employeeAttendance = 
                    new ManagerMonthlyAttendanceResponse.EmployeeMonthlyAttendance(employeeId, employeeName, departmentName, paidDays, days);
                
                employeeAttendances.add(employeeAttendance);
                
                log.info("Processed team member {} with {} attendance days and {} paid days", 
                         employeeId, days.size(), paidDays);
            }
            
            log.info("Returning manager attendance for {} team members in {}-{}", 
                     employeeAttendances.size(), year, month);
            
            return new ManagerMonthlyAttendanceResponse(employeeAttendances);
            
        } catch (Exception e) {
            log.error("Error getting manager monthly attendance for manager {} in {}-{}: {}", 
                     managerId, year, month, e.getMessage());
            throw new DateWiseAttendanceException("Failed to get manager monthly attendance", e);
        }
    }


    /**
     * Determine the status code for a specific day (assumes attendance record exists)
     */
    private String determineDayStatus(DateWiseAttendance dayAttendance, String employeeId, int year, int month, int day) {
        try {
            DateWiseAttendance.EmployeeAttendance employeeAttendance = 
                dayAttendance.getEmployeeAttendance().get(employeeId);
            
            // Check if it's a holiday
            if (employeeAttendance.isHoliday()) {
                return "H";
            }
            
            // Calculate total hours from activities
            float totalHours = calculateTotalHours(employeeAttendance);
            float leaveUtilized = employeeAttendance.getLeaveUtilized();
            
            // Determine status based on hours and leave utilization
            if (leaveUtilized == 1.0f) {
                return "L"; // Leave utilized = 1
            } else if (leaveUtilized == 0.5f) {
                if (totalHours >= 4.0f && totalHours < 8.0f) {
                    return "P/L"; // Leave utilized = 0.5 and 4 <= hours < 8
                } else {
                    return "P/A"; // Half day
                }
            } else if (leaveUtilized == 0.0f) {
                if (totalHours >= 8.0f) {
                    return "P"; // Present (hours >= 8)
                } else if (totalHours >= 4.0f && totalHours < 8.0f) {
                    return "P/A"; // Half day (4 <= hours < 8)
                } else {
                    return "A"; // Absent (hours < 4)
                }
            } else {
                // Default case
                if (totalHours >= 8.0f) {
                    return "P";
                } else if (totalHours >= 4.0f) {
                    return "P/A";
                } else {
                    return "A";
                }
            }
            
        } catch (Exception e) {
            log.error("Error determining day status for employee {} on {}-{}-{}: {}", 
                     employeeId, year, month, day, e.getMessage());
            return "A"; // Default to absent on error
        }
    }

    /**
     * Calculate total hours from the latest activity only, fallback to workingHours if no activities
     */
    private float calculateTotalHours(DateWiseAttendance.EmployeeAttendance employeeAttendance) {
        // If there are activities, use the latest activity
        if (employeeAttendance.getActivity() != null && !employeeAttendance.getActivity().isEmpty()) {
            // Get the latest activity (last in the list)
            DateWiseAttendance.Activity latestActivity = employeeAttendance.getActivity()
                .get(employeeAttendance.getActivity().size() - 1);
            
            return latestActivity.getHours();
        }
        
        // If no activities, use workingHours as fallback
        if (employeeAttendance.getWorkingHours() > 0.0f) {
            return employeeAttendance.getWorkingHours();
        }
        
        // If neither activities nor workingHours, return 0
        return 0.0f;
    }

    /**
     * Check if date is before employee's joining date
     */
    private boolean isBeforeJoiningDate(String employeeId, LocalDate date) {
        try {
            Optional<Employee> employeeOpt = employeeRepository.findByEmployeeId(employeeId);
            
            if (employeeOpt.isPresent()) {
                Employee employee = employeeOpt.get();
                if (employee.getJoiningDate() != null) {
                    boolean isBeforeJoining = date.isBefore(employee.getJoiningDate());
                    log.info("Employee {} joining date: {}, checking date: {}, isBeforeJoining: {}", 
                             employeeId, employee.getJoiningDate(), date, isBeforeJoining);
                    return isBeforeJoining;
                } else {
                    log.info("Employee {} has no joining date set", employeeId);
                    return false;
                }
            } else {
                log.warn("Employee {} not found", employeeId);
                return false;
            }
            
        } catch (Exception e) {
            log.error("Error checking joining date for employee {}: {}", employeeId, e.getMessage());
            return false;
        }
    }

    /**
     * Helper method to get company ID from user
     */
    private String getCompanyIdFromUser(String updatedBy) {
        try {
            Optional<Employee> employeeOpt = employeeRepository.findByEmployeeId(updatedBy);
            if (employeeOpt.isPresent()) {
                return employeeOpt.get().getCompanyId();
            }
            log.warn("User {} not found in employee repository, cannot determine company ID.", updatedBy);
            return null;
        } catch (Exception e) {
            log.error("Error getting company ID for user {}: {}", updatedBy, e.getMessage());
            return null;
        }
    }
} 