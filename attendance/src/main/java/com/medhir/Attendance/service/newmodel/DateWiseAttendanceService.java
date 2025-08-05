package com.medhir.Attendance.service.newmodel;

import com.medhir.Attendance.dto.newmodel.AttendanceStatus;
import com.medhir.Attendance.dto.newmodel.BulkDateAttendanceRequest;
import com.medhir.Attendance.exception.DateWiseAttendanceException;
import com.medhir.Attendance.model.newmodel.DateWiseAttendance;
import com.medhir.Attendance.repository.newmodel.DateWiseAttendanceRepository;
import com.medhir.Attendance.util.EpochUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Service
@Slf4j
public class DateWiseAttendanceService {

    @Autowired
    private DateWiseAttendanceRepository repository;
    
    @Autowired
    private AttendanceProcessingService processingService;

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
} 