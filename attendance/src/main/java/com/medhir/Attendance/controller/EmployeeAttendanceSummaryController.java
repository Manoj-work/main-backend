package com.medhir.Attendance.controller;

import com.medhir.Attendance.model.Employee;
import com.medhir.Attendance.model.EmployeeAttendanceSummary;
import com.medhir.Attendance.repository.EmployeeRepository;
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

@RestController
@RequestMapping("/api/employee-attendance-summary")
public class EmployeeAttendanceSummaryController {

    @Autowired
    private EmployeeAttendanceSummaryService summaryService;
    @Autowired
    private EmployeeRepository employeeRepository;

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
    public ResponseEntity<?> getAttendanceSummary(@PathVariable String employeeId) {
        EmployeeAttendanceSummary summary = summaryService.getAttendanceSummary(employeeId);
        if (summary == null) {
            return ResponseEntity.notFound().build();
        }
        Map<String, Integer> statusCounts = summaryService.getStatusCounts(summary);
        Map<String, Object> response = new HashMap<>();
        response.put("attendanceSummary", summary);
        response.put("statusCounts", statusCounts);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/company/{companyId}")
        public ResponseEntity<?> getCompanyAttendance(@PathVariable String companyId) {
            List<Employee> employees = employeeRepository.findByCompanyId(companyId);
            List<String> empIds = new ArrayList<>();
            for (Employee emp : employees) empIds.add(emp.getEmployeeId());
            List<EmployeeAttendanceSummary> summaries = summaryService.getAttendanceSummariesForEmployees(empIds);
            Map<String, Integer> statusCounts = summaryService.getStatusCountsForSummaries(summaries);
            Map<String, Object> response = new HashMap<>();
            response.put("attendanceSummaries", summaries);
            response.put("statusCounts", statusCounts);
            return ResponseEntity.ok(response);
    }



    @GetMapping("/{employeeId}/{year}/{month}")
    public ResponseEntity<?> getMonthlyAttendanceSummary(
            @PathVariable String employeeId,
            @PathVariable String year,
            @PathVariable String month) {
        Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days = summaryService.getMonthlyAttendance(employeeId, year, month);
        if (days == null) {
            return ResponseEntity.notFound().build();
        }
        // Count status flags for the month
        Map<String, Integer> statusCounts = new HashMap<>();
        for (EmployeeAttendanceSummary.DayAttendanceMeta meta : days.values()) {
            if (meta != null && meta.getStatusCode() != null) {
                statusCounts.put(meta.getStatusCode(), statusCounts.getOrDefault(meta.getStatusCode(), 0) + 1);
            }
        }
        Map<String, Object> response = new HashMap<>();
        response.put("days", days);
        response.put("statusCounts", statusCounts);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/company/{companyId}/{year}/{month}")
    public ResponseEntity<?> getCompanyMonthlyAttendance(@PathVariable String companyId, @PathVariable String year, @PathVariable String month) {
        List<Employee> employees = employeeRepository.findByCompanyId(companyId);
        List<String> empIds = new ArrayList<>();
        for (Employee emp : employees) empIds.add(emp.getEmployeeId());
        List<Map<String, Object>> allMonthly = new ArrayList<>();
        Map<String, Integer> statusCounts = new HashMap<>();
        for (String empId : empIds) {
            Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days = summaryService.getMonthlyAttendance(empId, year, month);
            if (days != null) {
                Map<String, Object> empAttendance = new HashMap<>();
                empAttendance.put("employeeId", empId);
                empAttendance.put("days", days);
                allMonthly.add(empAttendance);
                for (EmployeeAttendanceSummary.DayAttendanceMeta meta : days.values()) {
                    if (meta != null && meta.getStatusCode() != null) {
                        statusCounts.put(meta.getStatusCode(), statusCounts.getOrDefault(meta.getStatusCode(), 0) + 1);
                    }
                }
            }
        }
        Map<String, Object> response = new HashMap<>();
        response.put("monthlyAttendance", allMonthly);
        response.put("statusCounts", statusCounts);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/manager/{managerId}/{year}/{month}")
    public ResponseEntity<?> getManagerTeamMonthlyAttendance(@PathVariable String managerId, @PathVariable String year, @PathVariable String month) {
        Optional<Employee> managerOpt = employeeRepository.findByEmployeeId(managerId);
        if (!managerOpt.isPresent()) return ResponseEntity.notFound().build();
        Employee manager = managerOpt.get();
        List<String> teamIds = manager.getAssignTo();
        if (teamIds == null) teamIds = new ArrayList<>();
        if (!teamIds.contains(managerId)) teamIds.add(managerId); // include manager himself
        List<Map<String, Object>> allMonthly = new ArrayList<>();
        Map<String, Integer> statusCounts = new HashMap<>();
        for (String empId : teamIds) {
            Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days = summaryService.getMonthlyAttendance(empId, year, month);
            if (days != null) {
                Map<String, Object> empAttendance = new HashMap<>();
                empAttendance.put("employeeId", empId);
                empAttendance.put("days", days);
                allMonthly.add(empAttendance);
                for (EmployeeAttendanceSummary.DayAttendanceMeta meta : days.values()) {
                    if (meta != null && meta.getStatusCode() != null) {
                        statusCounts.put(meta.getStatusCode(), statusCounts.getOrDefault(meta.getStatusCode(), 0) + 1);
                    }
                }
            }
        }
        Map<String, Object> response = new HashMap<>();
        response.put("monthlyAttendance", allMonthly);
        response.put("statusCounts", statusCounts);
        return ResponseEntity.ok(response);
    }
}