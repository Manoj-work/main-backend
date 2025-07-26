package com.medhir.Attendance.controller;

import com.medhir.Attendance.dto.AttendanceUpdateRequest;
import com.medhir.Attendance.dto.BulkDateAttendanceRequest;
import com.medhir.Attendance.dto.EmployeeStatus;
import com.medhir.Attendance.model.DepartmentModel;
import com.medhir.Attendance.model.Employee;
import com.medhir.Attendance.model.EmployeeAttendanceSummary;
import com.medhir.Attendance.model.LeaveBalance;
import com.medhir.Attendance.repository.EmployeeRepository;
import com.medhir.Attendance.repository.DepartmentRepository;
import com.medhir.Attendance.repository.LeaveBalanceRepository;
import com.medhir.Attendance.service.EmployeeAttendanceSummaryService;
import com.medhir.Attendance.service.EmployeeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Optional;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/attendance-summary")
public class EmployeeAttendanceSummaryController {

    private static final Logger logger = LoggerFactory.getLogger(EmployeeAttendanceSummaryController.class);

    @Autowired
    private EmployeeAttendanceSummaryService summaryService;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private LeaveBalanceRepository leaveBalanceRepository;

    @PostMapping("/employee/manual-bulk-checkin")
    public ResponseEntity<?> updateAttendanceSummary(@RequestBody AttendanceUpdateRequest request) {
        try {
            summaryService.updateAttendanceSummary(request.employeeId, request.dateStatusMap);
            return ResponseEntity.ok("Attendance summary updated successfully");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/date/bulk-attendance")
    public ResponseEntity<?> updateBulkDateAttendance(@RequestBody BulkDateAttendanceRequest request) {
        List<String> success = new ArrayList<>();
        Map<String, String> failed = new HashMap<>();

        for (EmployeeStatus empStatus : request.employeeStatuses) {
            try {
                Map<String, String> dateStatusMap = new HashMap<>();
                dateStatusMap.put(request.date, empStatus.statusCode);
                summaryService.updateAttendanceSummary(empStatus.employeeId, dateStatusMap);
                success.add(empStatus.employeeId);
            } catch (Exception e) {
                failed.put(empStatus.employeeId, e.getMessage());
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("date", request.date);
        response.put("updated", success);
        response.put("failed", failed);
        return ResponseEntity.ok(response);
    }

    // not in use now
    @PostMapping("/employee/manual-bulk-checkin-batch")
    public ResponseEntity<?> updateAttendanceSummaryBatch(@RequestBody List<AttendanceUpdateRequest> requests) {
        List<String> success = new ArrayList<>();
        Map<String, String> failed = new HashMap<>();
        for (AttendanceUpdateRequest request : requests) {
            try {
                summaryService.updateAttendanceSummary(request.employeeId, request.dateStatusMap);
                success.add(request.employeeId);
            } catch (Exception e) {
                failed.put(request.employeeId, e.getMessage());
            }
        }
        Map<String, Object> response = new HashMap<>();
        response.put("updated", success);
        response.put("failed", failed);
        return ResponseEntity.ok(response);
    }

    // not using now
    @GetMapping("/{employeeId}")
    public ResponseEntity<?> getAttendanceSummary(@PathVariable String employeeId) {
        EmployeeAttendanceSummary summary = summaryService.getAttendanceSummary(employeeId);
        if (summary == null) {
            return ResponseEntity.notFound().build();
        }
        // Default to current year and month for summary counts
        String year = String.valueOf(java.time.LocalDate.now().getYear());
        String month = String.valueOf(java.time.LocalDate.now().getMonthValue());
        Map<String, Integer> statusCounts = summaryService.getStatusCounts(summary, year, month);
        Map<String, Object> response = new HashMap<>();
        response.put("attendanceSummary", summary);
        response.put("statusCounts", statusCounts);
        return ResponseEntity.ok(response);
    }


    @GetMapping("/{employeeId}/{year}/{month}")
    public ResponseEntity<?> getMonthlyAttendanceSummary(
            @PathVariable String employeeId,
            @PathVariable String year,
            @PathVariable String month) {
        logger.info("Fetching monthly attendance for employeeId={}, year={}, month={}", employeeId, year, month);

        Map<String, Object> response = summaryService.getMonthlyAttendanceSummary(employeeId, year, month);

        return ResponseEntity.ok(response);
    }


    @GetMapping("/hr/{companyId}/{year}/{month}")
    public ResponseEntity<?> getCompanyMonthlyAttendance(
            @PathVariable String companyId,
            @PathVariable String year,
            @PathVariable String month) {

        Map<String, Object> response = summaryService.getCompanyMonthlyAttendance(companyId, year, month);
        return ResponseEntity.ok(response);
    }


    @GetMapping("/manager/{managerId}/{year}/{month}")
    public ResponseEntity<?> getManagerTeamMonthlyAttendance(
            @PathVariable String managerId,
            @PathVariable String year,
            @PathVariable String month) {

        Map<String, Object> response = summaryService.getManagerTeamMonthlyAttendance(managerId, year, month);
        if (response == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(response);
    }





}