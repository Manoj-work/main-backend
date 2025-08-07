package com.medhir.rest.service.leave;

import com.medhir.rest.model.DateWiseAttendance;
import com.medhir.rest.model.leave.LeaveModel;
import com.medhir.rest.repository.DateWiseAttendanceRepository;
import com.medhir.rest.service.leave.LeaveBalanceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Optional;

@Service
@Slf4j
public class LeaveApprovalAttendanceService {

    @Autowired
    private DateWiseAttendanceRepository dateWiseAttendanceRepository;

    @Autowired
    private LeaveBalanceService leaveBalanceService;

    /**
     * Process leave approval for past dates and update attendance
     * @param leave The approved leave
     */
    public void processLeaveApprovalForPastDates(LeaveModel leave) {
        try {
            log.info("Processing leave approval for past dates. Leave ID: {}, Employee: {}, Dates: {}", 
                     leave.getLeaveId(), leave.getEmployeeId(), leave.getLeaveDates());

            // Only process if leave is approved
            if (!"Approved".equals(leave.getStatus())) {
                log.info("Leave {} is not approved, skipping attendance update", leave.getLeaveId());
                return;
            }

            LocalDate currentDate = LocalDate.now();

            // Process each leave date - only for past dates
            for (LocalDate leaveDate : leave.getLeaveDates()) {
                if (leaveDate.isBefore(currentDate)) {
                    log.info("Processing past leave date: {} for employee: {}", leaveDate, leave.getEmployeeId());
                    processLeaveDate(leave, leaveDate);
                } else {
                    log.info("Skipping future/current leave date: {} for employee: {} (only processing past dates)", 
                             leaveDate, leave.getEmployeeId());
                }
            }

            log.info("Successfully processed leave approval for past dates. Leave ID: {}", leave.getLeaveId());

        } catch (Exception e) {
            log.error("Error processing leave approval for past dates. Leave ID: {}, Error: {}", 
                     leave.getLeaveId(), e.getMessage());
            throw new RuntimeException("Failed to process leave approval for past dates", e);
        }
    }

    /**
     * Process a single leave date (only for past dates)
     */
    private void processLeaveDate(LeaveModel leave, LocalDate leaveDate) {
        try {
            String employeeId = leave.getEmployeeId();
            String leaveType = leave.getLeaveName(); // "Leave" or "Comp-Off"
            String shiftType = leave.getShiftType(); // "FULL_DAY" or "FIRST_HALF"/"SECOND_HALF"
            
            log.info("Processing past leave date: {} for employee: {} with type: {} and shift: {}", 
                     leaveDate, employeeId, leaveType, shiftType);

            // Get existing attendance for this date
            Optional<DateWiseAttendance> attendanceOpt = getAttendanceForDate(leaveDate);
            if (attendanceOpt.isEmpty()) {
                log.info("No attendance record found for past date: {}, creating new record", leaveDate);
                createNewAttendanceRecord(leave, leaveDate);
                return;
            }

            DateWiseAttendance attendance = attendanceOpt.get();
            DateWiseAttendance.EmployeeAttendance employeeAttendance = 
                attendance.getEmployeeAttendance().get(employeeId);

            if (employeeAttendance == null) {
                log.info("No employee attendance found for employee: {} on past date: {}, creating new record", 
                         employeeId, leaveDate);
                createNewEmployeeAttendance(attendance, leave, leaveDate);
                return;
            }

            // Process existing attendance based on working hours and leave type
            processExistingAttendance(attendance, employeeAttendance, leave, leaveDate);

        } catch (Exception e) {
            log.error("Error processing past leave date {} for employee {}: {}", 
                     leaveDate, leave.getEmployeeId(), e.getMessage());
        }
    }

    /**
     * Get attendance record for a specific date
     */
    private Optional<DateWiseAttendance> getAttendanceForDate(LocalDate date) {
        try {
            String attendanceId = DateWiseAttendance.generateId(date.getYear(), date.getMonthValue(), date.getDayOfMonth());
            return dateWiseAttendanceRepository.findById(attendanceId);
        } catch (Exception e) {
            log.error("Error getting attendance for date {}: {}", date, e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Create new attendance record for past date
     */
    private void createNewAttendanceRecord(LeaveModel leave, LocalDate leaveDate) {
        try {
            String employeeId = leave.getEmployeeId();
            String shiftType = leave.getShiftType();
            
            // Create new attendance record for past date
            DateWiseAttendance attendance = new DateWiseAttendance();
            attendance.setYear(leaveDate.getYear());
            attendance.setMonth(leaveDate.getMonthValue());
            attendance.setDay(leaveDate.getDayOfMonth());
            attendance.setIdFromDate();
            attendance.setEmployeeAttendance(new java.util.HashMap<>());

            // Create employee attendance
            DateWiseAttendance.EmployeeAttendance employeeAttendance = createEmployeeAttendance(leave, leaveDate);
            attendance.getEmployeeAttendance().put(employeeId, employeeAttendance);

            // Save the attendance record
            dateWiseAttendanceRepository.save(attendance);
            log.info("Created new attendance record for employee: {} on past date: {}", employeeId, leaveDate);

            // Update leave balance for new attendance records
            float leaveUtilized = employeeAttendance.getLeaveUtilized();
            if (leaveUtilized > 0) {
                updateLeaveBalance(employeeId, leaveDate.getYear(), leaveDate.getMonthValue(), leaveUtilized, true);
                log.info("Updated leave balance for employee: {} on past date: {} by {}", 
                         employeeId, leaveDate, leaveUtilized);
            }

        } catch (Exception e) {
            log.error("Error creating new attendance record for employee: {} on past date: {}: {}", 
                     leave.getEmployeeId(), leaveDate, e.getMessage());
        }
    }

    /**
     * Create new employee attendance record for past date
     */
    private void createNewEmployeeAttendance(DateWiseAttendance attendance, LeaveModel leave, LocalDate leaveDate) {
        try {
            String employeeId = leave.getEmployeeId();
            
            // Create employee attendance for past date
            DateWiseAttendance.EmployeeAttendance employeeAttendance = createEmployeeAttendance(leave, leaveDate);
            attendance.getEmployeeAttendance().put(employeeId, employeeAttendance);

            // Save the attendance record
            dateWiseAttendanceRepository.save(attendance);
            log.info("Created new employee attendance for employee: {} on past date: {}", employeeId, leaveDate);

            // Update leave balance for new employee attendance records
            float leaveUtilized = employeeAttendance.getLeaveUtilized();
            if (leaveUtilized > 0) {
                updateLeaveBalance(employeeId, leaveDate.getYear(), leaveDate.getMonthValue(), leaveUtilized, true);
                log.info("Updated leave balance for employee: {} on past date: {} by {}", 
                         employeeId, leaveDate, leaveUtilized);
            }

        } catch (Exception e) {
            log.error("Error creating new employee attendance for employee: {} on past date: {}: {}", 
                     leave.getEmployeeId(), leaveDate, e.getMessage());
        }
    }

    /**
     * Create employee attendance object based on leave
     */
    private DateWiseAttendance.EmployeeAttendance createEmployeeAttendance(LeaveModel leave, LocalDate leaveDate) {
        DateWiseAttendance.EmployeeAttendance employeeAttendance = new DateWiseAttendance.EmployeeAttendance();
        
        // Set basic fields
        employeeAttendance.setFirstCheckIn(null);
        employeeAttendance.setLastCheckOut(null);
        employeeAttendance.setWorkingHours(0.0f);
        employeeAttendance.setHoliday(false);
        employeeAttendance.setActivity(new java.util.ArrayList<>());

        // Set leave utilized based on shift type
        if ("FULL_DAY".equals(leave.getShiftType())) {
            employeeAttendance.setLeaveUtilized(1.0f);
        } else if ("FIRST_HALF".equals(leave.getShiftType()) || "SECOND_HALF".equals(leave.getShiftType())) {
            employeeAttendance.setLeaveUtilized(0.5f);
        } else {
            employeeAttendance.setLeaveUtilized(0.0f);
        }

        // Add activity log
        DateWiseAttendance.Activity activity = new DateWiseAttendance.Activity();
        activity.setUpdatedBy("SYSTEM");
        activity.setUpdatedAt(System.currentTimeMillis() / 1000); // epoch seconds
        activity.setType("leave_approval");
        activity.setHours(employeeAttendance.getLeaveUtilized());
        
        employeeAttendance.getActivity().add(activity);

        return employeeAttendance;
    }

    /**
     * Process existing attendance based on working hours and leave type
     */
    private void processExistingAttendance(DateWiseAttendance attendance, 
                                         DateWiseAttendance.EmployeeAttendance employeeAttendance,
                                         LeaveModel leave, LocalDate leaveDate) {
        try {
            String employeeId = leave.getEmployeeId();
            String shiftType = leave.getShiftType();
            float currentLeaveUtilized = employeeAttendance.getLeaveUtilized();
            float workingHours = employeeAttendance.getWorkingHours();

            log.info("Processing existing attendance for employee: {} on date: {}. " +
                     "Working hours: {}, Current leave utilized: {}, Shift type: {}", 
                     employeeId, leaveDate, workingHours, currentLeaveUtilized, shiftType);

            // Case 1: Working hours >= 8 (Present)
            if (workingHours >= 8.0f) {
                log.info("Employee {} is present ({} hours), no leave processing needed", employeeId, workingHours);
                return;
            }

            // Case 2: Working hours between 4-8 (Half Day)
            if (workingHours >= 4.0f && workingHours < 8.0f) {
                processHalfDayCase(employeeAttendance, leave, currentLeaveUtilized, employeeId, leaveDate);
            }

            // Case 3: Working hours < 4 (Absent)
            if (workingHours < 4.0f) {
                processAbsentCase(employeeAttendance, leave, currentLeaveUtilized, employeeId, leaveDate);
            }

            // Save the updated attendance
            dateWiseAttendanceRepository.save(attendance);
            log.info("Updated attendance for employee: {} on date: {}", employeeId, leaveDate);

        } catch (Exception e) {
            log.error("Error processing existing attendance for employee: {} on date: {}: {}", 
                     leave.getEmployeeId(), leaveDate, e.getMessage());
        }
    }

    /**
     * Process half-day case (4 <= hours < 8)
     */
    private void processHalfDayCase(DateWiseAttendance.EmployeeAttendance employeeAttendance, 
                                   LeaveModel leave, float currentLeaveUtilized, 
                                   String employeeId, LocalDate leaveDate) {
        try {
            String shiftType = leave.getShiftType();
            float newLeaveUtilized = currentLeaveUtilized;
            float leaveBalanceChange = 0.0f;

            log.info("Processing half-day case for employee: {} with current leave utilized: {}", 
                     employeeId, currentLeaveUtilized);

            if (currentLeaveUtilized == 0.5f) {
                // Already has 0.5 leave utilized, no change needed
                log.info("Employee {} already has 0.5 leave utilized, no change needed", employeeId);
                return;
            }

            if (currentLeaveUtilized == 0.0f) {
                if ("FULL_DAY".equals(shiftType)) {
                    // Full day leave approved, but employee worked half day
                    newLeaveUtilized = 0.5f;
                    leaveBalanceChange = 0.5f;
                    log.info("Employee {} worked half day but has full day leave, set leave utilized to 0.5", employeeId);
                } else if ("FIRST_HALF".equals(shiftType) || "SECOND_HALF".equals(shiftType)) {
                    // Half day leave approved, matches working hours
                    newLeaveUtilized = 0.5f;
                    leaveBalanceChange = 0.5f;
                    log.info("Employee {} has half day leave approved, set leave utilized to 0.5", employeeId);
                }
            }

            // Update leave utilized and balance
            if (newLeaveUtilized != currentLeaveUtilized) {
                employeeAttendance.setLeaveUtilized(newLeaveUtilized);
                updateLeaveBalance(employeeId, leaveDate.getYear(), leaveDate.getMonthValue(), leaveBalanceChange, true);
                
                // Add activity log
                addActivityLog(employeeAttendance, "leave_approval", newLeaveUtilized);
                
                log.info("Updated employee {} leave utilized to {} and balance by {}", 
                         employeeId, newLeaveUtilized, leaveBalanceChange);
            }

        } catch (Exception e) {
            log.error("Error processing half-day case for employee: {}: {}", employeeId, e.getMessage());
        }
    }

    /**
     * Process absent case (hours < 4)
     */
    private void processAbsentCase(DateWiseAttendance.EmployeeAttendance employeeAttendance, 
                                  LeaveModel leave, float currentLeaveUtilized, 
                                  String employeeId, LocalDate leaveDate) {
        try {
            String shiftType = leave.getShiftType();
            float newLeaveUtilized = currentLeaveUtilized;
            float leaveBalanceChange = 0.0f;

            log.info("Processing absent case for employee: {} with current leave utilized: {}", 
                     employeeId, currentLeaveUtilized);

            if (currentLeaveUtilized == 1.0f) {
                // Already has full day leave utilized, no change needed
                log.info("Employee {} already has full day leave utilized, no change needed", employeeId);
                return;
            }

            if (currentLeaveUtilized == 0.5f) {
                if ("FULL_DAY".equals(shiftType)) {
                    // Half day leave was utilized, but full day leave is approved
                    newLeaveUtilized = 0.5f; // Keep at 0.5 since only 0.5 more is needed
                    leaveBalanceChange = 0.5f;
                    log.info("Employee {} had 0.5 leave utilized, full day leave approved, adding 0.5 more", employeeId);
                } else if ("FIRST_HALF".equals(shiftType) || "SECOND_HALF".equals(shiftType)) {
                    // Half day leave approved, matches current utilization
                    log.info("Employee {} already has 0.5 leave utilized, half day leave approved, no change needed", employeeId);
                    return;
                }
            }

            if (currentLeaveUtilized == 0.0f) {
                if ("FULL_DAY".equals(shiftType)) {
                    // Full day leave approved for absent employee
                    newLeaveUtilized = 1.0f;
                    leaveBalanceChange = 1.0f;
                    log.info("Employee {} was absent, full day leave approved, set leave utilized to 1.0", employeeId);
                } else if ("FIRST_HALF".equals(shiftType) || "SECOND_HALF".equals(shiftType)) {
                    // Half day leave approved for absent employee
                    newLeaveUtilized = 0.5f;
                    leaveBalanceChange = 0.5f;
                    log.info("Employee {} was absent, half day leave approved, set leave utilized to 0.5", employeeId);
                }
            }

            // Update leave utilized and balance
            if (newLeaveUtilized != currentLeaveUtilized) {
                employeeAttendance.setLeaveUtilized(newLeaveUtilized);
                updateLeaveBalance(employeeId, leaveDate.getYear(), leaveDate.getMonthValue(), leaveBalanceChange, true);
                
                // Add activity log
                addActivityLog(employeeAttendance, "leave_approval", newLeaveUtilized);
                
                log.info("Updated employee {} leave utilized to {} and balance by {}", 
                         employeeId, newLeaveUtilized, leaveBalanceChange);
            }

        } catch (Exception e) {
            log.error("Error processing absent case for employee: {}: {}", employeeId, e.getMessage());
        }
    }

    /**
     * Update leave balance for the employee
     */
    private void updateLeaveBalance(String employeeId, int year, int month, float amount, boolean isAdding) {
        try {
            if (amount > 0) {
                leaveBalanceService.updateLeaveBalance(employeeId, year, month, amount, isAdding);
                log.info("Updated leave balance for employee: {} in {}-{} by {} (adding: {})", 
                         employeeId, year, month, amount, isAdding);
            }
        } catch (Exception e) {
            log.error("Error updating leave balance for employee: {} in {}-{}: {}", 
                     employeeId, year, month, e.getMessage());
        }
    }

    /**
     * Add activity log to employee attendance
     */
    private void addActivityLog(DateWiseAttendance.EmployeeAttendance employeeAttendance, 
                               String type, float hours) {
        try {
            DateWiseAttendance.Activity activity = new DateWiseAttendance.Activity();
            activity.setUpdatedBy("SYSTEM");
            activity.setUpdatedAt(System.currentTimeMillis() / 1000); // epoch seconds
            activity.setType(type);
            activity.setHours(hours);
            
            if (employeeAttendance.getActivity() == null) {
                employeeAttendance.setActivity(new java.util.ArrayList<>());
            }
            
            employeeAttendance.getActivity().add(activity);
            
        } catch (Exception e) {
            log.error("Error adding activity log: {}", e.getMessage());
        }
    }
} 