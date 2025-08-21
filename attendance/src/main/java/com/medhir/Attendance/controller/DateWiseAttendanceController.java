package com.medhir.Attendance.controller;

import com.medhir.Attendance.dto.*;
import com.medhir.Attendance.exception.PayrollFreezeException;
import com.medhir.Attendance.model.DateWiseAttendance;
import com.medhir.Attendance.service.DateWiseAttendanceService;
import com.medhir.Attendance.util.EmployeeAttendanceMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/attendance")
@Slf4j
public class DateWiseAttendanceController {

    @Autowired
    private DateWiseAttendanceService attendanceService;
    
    @Autowired
    private DateWiseAttendanceMapper mapper;

    /**
     * Get attendance for a specific date
     */
    @GetMapping("/date/{year}/{month}/{day}")
    public ResponseEntity<?> getAttendanceByDate(
            @PathVariable int year,
            @PathVariable int month,
            @PathVariable int day) {
        try {
            Optional<DateWiseAttendance> attendance = attendanceService.getAttendanceByDate(year, month, day);
            if (attendance.isPresent()) {
                return ResponseEntity.ok(mapper.toResponse(attendance.get()));
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("Error fetching attendance for date {}-{}-{}: {}", year, month, day, e.getMessage());
            return ResponseEntity.internalServerError().body("Error fetching attendance data");
        }
    }

    /**
     * Get attendance for a specific employee on a specific date
     */
    @GetMapping("/employee/{employeeId}/date/{year}/{month}/{day}")
    public ResponseEntity<?> getEmployeeAttendance(
            @PathVariable String employeeId,
            @PathVariable int year,
            @PathVariable int month,
            @PathVariable int day) {
        try {
            Optional<DateWiseAttendance.EmployeeAttendance> attendance = 
                attendanceService.getEmployeeAttendance(year, month, day, employeeId);
            if (attendance.isPresent()) {
                // Convert to response with formatted dates
                EmployeeAttendanceResponse response = EmployeeAttendanceMapper.toResponse(attendance.get());
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("Error fetching attendance for employee {} on date {}-{}-{}: {}", 
                     employeeId, year, month, day, e.getMessage());
            return ResponseEntity.internalServerError().body("Error fetching employee attendance data");
        }
    }

    /**
     * Get monthly attendance for a specific employee
     */
    @GetMapping("/employee/{employeeId}/month/{year}/{month}")
    public ResponseEntity<?> getEmployeeMonthlyAttendance(
            @PathVariable String employeeId,
            @PathVariable int year,
            @PathVariable int month) {
        try {
            List<DateWiseAttendance> monthlyAttendance = 
                attendanceService.getEmployeeMonthlyAttendance(year, month, employeeId);
            return ResponseEntity.ok(monthlyAttendance);
        } catch (Exception e) {
            log.error("Error fetching monthly attendance for employee {} in {}-{}: {}", 
                     employeeId, year, month, e.getMessage());
            return ResponseEntity.internalServerError().body("Error fetching monthly attendance data");
        }
    }

    /**
     * Get employee monthly attendance with status codes
     */
    @GetMapping("/employee/{employeeId}/{year}/{month}")
    public ResponseEntity<?> getEmployeeMonthlyAttendanceWithStatus(
            @PathVariable String employeeId,
            @PathVariable int year,
            @PathVariable int month) {
        try {
            EmployeeMonthlyAttendanceResponse response = 
                attendanceService.getEmployeeMonthlyAttendance(employeeId, year, month);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching monthly attendance with status for employee {} in {}-{}: {}", 
                     employeeId, year, month, e.getMessage());
            return ResponseEntity.internalServerError().body("Error fetching monthly attendance data");
        }
    }

    /**
     * Get company monthly attendance for HR
     */
    @GetMapping("/hr/{companyId}/{year}/{month}")
    public ResponseEntity<?> getCompanyMonthlyAttendance(
            @PathVariable String companyId,
            @PathVariable int year,
            @PathVariable int month) {
        try {
            CompanyMonthlyAttendanceResponse response =
                attendanceService.getCompanyMonthlyAttendance(companyId, year, month);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching company monthly attendance for company {} in {}-{}: {}", 
                     companyId, year, month, e.getMessage());
            return ResponseEntity.internalServerError().body("Error fetching company monthly attendance data");
        }
    }

    /**
     * Get manager's team monthly attendance
     */
    @GetMapping("/manager/{managerId}/{year}/{month}")
    public ResponseEntity<?> getManagerMonthlyAttendance(
            @PathVariable String managerId,
            @PathVariable int year,
            @PathVariable int month) {
        try {
            ManagerMonthlyAttendanceResponse response = 
                attendanceService.getManagerMonthlyAttendance(managerId, year, month);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error fetching manager monthly attendance for manager {} in {}-{}: {}", 
                     managerId, year, month, e.getMessage());
            return ResponseEntity.internalServerError().body("Error fetching manager monthly attendance data");
        }
    }

    /**
     * Update employee check-in
     */
    @PostMapping("/checkin")
    public ResponseEntity<?> updateEmployeeCheckIn(@RequestBody CheckInRequest request) {
        try {
            DateWiseAttendance attendance = attendanceService.updateEmployeeCheckIn(
                request.getYear(), request.getMonth(), request.getDay(),
                request.getEmployeeId(), request.getUpdatedBy(), request.getCheckInTimeEpoch());
            return ResponseEntity.ok(mapper.toResponse(attendance));
        } catch (Exception e) {
            log.error("Error updating check-in for employee {}: {}", request.getEmployeeId(), e.getMessage());
            return ResponseEntity.internalServerError().body("Error updating check-in");
        }
    }

    /**
     * Update employee check-out
     */
    @PostMapping("/checkout")
    public ResponseEntity<?> updateEmployeeCheckOut(@RequestBody CheckOutRequest request) {
        try {
            DateWiseAttendance attendance = attendanceService.updateEmployeeCheckOut(
                request.getYear(), request.getMonth(), request.getDay(),
                request.getEmployeeId(), request.getUpdatedBy(), request.getCheckOutTimeEpoch());
            return ResponseEntity.ok(mapper.toResponse(attendance));
        } catch (Exception e) {
            log.error("Error updating check-out for employee {}: {}", request.getEmployeeId(), e.getMessage());
            return ResponseEntity.internalServerError().body("Error updating check-out");
        }
    }

    /**
     * Manual attendance update
     */
    @PostMapping("/manual")
    public ResponseEntity<?> updateManualAttendance(@RequestBody ManualAttendanceRequest request) {
        try {
            DateWiseAttendance attendance = attendanceService.updateManualAttendance(
                request.getYear(), request.getMonth(), request.getDay(),
                request.getEmployeeId(), request.getUpdatedBy(), request.getHours());
            return ResponseEntity.ok(mapper.toResponse(attendance));
        } catch (Exception e) {
            log.error("Error updating manual attendance for employee {}: {}", request.getEmployeeId(), e.getMessage());
            return ResponseEntity.internalServerError().body("Error updating manual attendance");
        }
    }

    /**
     * Regularization attendance update
     */
    @PostMapping("/regularization")
    public ResponseEntity<?> updateRegularizationAttendance(@RequestBody RegularizationRequest request) {
        try {
            DateWiseAttendance attendance = attendanceService.updateRegularizationAttendance(
                request.getYear(), request.getMonth(), request.getDay(),
                request.getEmployeeId(), request.getUpdatedBy(), request.getHours(),
                request.isHoliday(), request.getLeaveUtilized());
            return ResponseEntity.ok(mapper.toResponse(attendance));
        } catch (Exception e) {
            log.error("Error updating regularization for employee {}: {}", request.getEmployeeId(), e.getMessage());
            return ResponseEntity.internalServerError().body("Error updating regularization");
        }
    }

    /**
     * Delete employee attendance for a specific date
     */
    @DeleteMapping("/employee/{employeeId}/date/{year}/{month}/{day}")
    public ResponseEntity<?> deleteEmployeeAttendance(
            @PathVariable String employeeId,
            @PathVariable int year,
            @PathVariable int month,
            @PathVariable int day) {
        try {
            boolean deleted = attendanceService.deleteEmployeeAttendance(year, month, day, employeeId);
            if (deleted) {
                return ResponseEntity.ok("Attendance deleted successfully");
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("Error deleting attendance for employee {} on date {}-{}-{}: {}", 
                     employeeId, year, month, day, e.getMessage());
            return ResponseEntity.internalServerError().body("Error deleting attendance");
        }
    }

    /**
     * Get monthly attendance statistics
     */
    @GetMapping("/stats/month/{year}/{month}")
    public ResponseEntity<?> getMonthlyAttendanceStats(
            @PathVariable int year,
            @PathVariable int month) {
        try {
            Map<String, Object> stats = attendanceService.getMonthlyAttendanceStats(year, month);
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            log.error("Error fetching monthly stats for {}-{}: {}", year, month, e.getMessage());
            return ResponseEntity.internalServerError().body("Error fetching monthly statistics");
        }
    }

    /**
     * Bulk update attendance for multiple employees on a specific date
     */
    @PostMapping("/bulk-date/{updatedBy}")
    public ResponseEntity<?> updateBulkDateAttendance(
            @PathVariable String updatedBy,
            @RequestBody BulkDateAttendanceRequest request) {
        try {
            DateWiseAttendance attendance = attendanceService.updateBulkDateAttendance(
                request.getDate(), request.getEmployeeStatuses(), updatedBy);
            return ResponseEntity.ok(mapper.toResponse(attendance));
        } catch (PayrollFreezeException e) {
            log.error("Payroll freeze validation failed: {}", e.getMessage());
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (Exception e) {
            log.error("Error updating bulk date attendance: {}", e.getMessage());
            return ResponseEntity.internalServerError().body("Error updating bulk date attendance");
        }
    }

    /**
     * Bulk update attendance for a single employee across multiple dates
     */
    @PostMapping("/bulk-employee/{updatedBy}")
    public ResponseEntity<?> updateBulkEmployeeAttendance(
            @PathVariable String updatedBy,
            @RequestBody BulkEmployeeAttendanceRequest request) {
        try {
            List<DateWiseAttendance> attendances = attendanceService.updateBulkEmployeeAttendance(
                request.getEmployeeId(), request.getDateStatusMap(), updatedBy);
            
            List<DateWiseAttendanceResponse> responses = attendances.stream()
                    .map(mapper::toResponse)
                    .collect(java.util.stream.Collectors.toList());
            
            return ResponseEntity.ok(responses);
        } catch (PayrollFreezeException e) {
            log.error("Payroll freeze validation failed: {}", e.getMessage());
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (Exception e) {
            log.error("Error updating bulk employee attendance: {}", e.getMessage());
            return ResponseEntity.internalServerError().body("Error updating bulk employee attendance");
        }
    }

} 