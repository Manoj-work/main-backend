package com.medhir.Attendance.controller;

import com.medhir.Attendance.model.EmployeeAttendanceSummary;
import com.medhir.Attendance.service.EmployeeAttendanceSummaryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/employee-attendance-summary")
public class EmployeeAttendanceSummaryController {

    @Autowired
    private EmployeeAttendanceSummaryService summaryService;

    // DTO for update request
    public static class AttendanceUpdateRequest {
        public String employeeId;
        public Map<String, String> dateStatusMap; // key: yyyy-MM-dd, value: statusCode (e.g. "PR", "AB")
    }

    @PostMapping("/update")
    public ResponseEntity<?> updateAttendanceSummary(@RequestBody AttendanceUpdateRequest request) {
        try {
            summaryService.updateAttendanceSummary(request.employeeId, request.dateStatusMap);
            return ResponseEntity.ok("Attendance summary updated successfully");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/{employeeId}")
    public ResponseEntity<EmployeeAttendanceSummary> getAttendanceSummary(@PathVariable String employeeId) {
        EmployeeAttendanceSummary summary = summaryService.getAttendanceSummary(employeeId);
        if (summary == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/{employeeId}/{year}/{month}")
    public ResponseEntity<Map<String, EmployeeAttendanceSummary.DayAttendanceMeta>> getMonthlyAttendanceSummary(
            @PathVariable String employeeId,
            @PathVariable String year,
            @PathVariable String month) {
        Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days = summaryService.getMonthlyAttendance(employeeId, year, month);
        if (days == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(days);
    }
}