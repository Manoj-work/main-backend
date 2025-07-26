package com.medhir.Attendance.controller;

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

    // DTO for update request
    public static class AttendanceUpdateRequest {
        public String employeeId;
        public Map<String, String> dateStatusMap; // key: yyyy-MM-dd, value: statusCode (e.g. "PR", "AB")
    }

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

    private void addWeeklyOffsToDays(Employee employee, String year, String month, Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days) {
        if (employee == null || employee.getDepartment() == null) return;
        Optional<DepartmentModel> deptOpt = departmentRepository.findByDepartmentId(employee.getDepartment());
        if (!deptOpt.isPresent()) return;
        DepartmentModel dept = deptOpt.get();
        List<String> weeklyHolidays = dept.getWeeklyHolidays();
        if (weeklyHolidays == null || weeklyHolidays.isEmpty()) return;
        int y = Integer.parseInt(year);
        int m = Integer.parseInt(month);
        LocalDate firstDay = LocalDate.of(y, m, 1);
        int lengthOfMonth = firstDay.lengthOfMonth();
        for (int d = 1; d <= lengthOfMonth; d++) {
            LocalDate date = LocalDate.of(y, m, d);
            String dayOfWeekFull = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH); // e.g. "Monday", "Saturday"
            boolean isWeeklyOff = weeklyHolidays.stream().anyMatch(wh -> wh != null && wh.equalsIgnoreCase(dayOfWeekFull));
            if (isWeeklyOff) {
                String dayStr = String.valueOf(d);
                if (!days.containsKey(dayStr) || days.get(dayStr) == null || days.get(dayStr).getStatusCode() == null) {
                    days.put(dayStr, new EmployeeAttendanceSummary.DayAttendanceMeta("H"));
                }
            }
        }
    }

    @GetMapping("/{employeeId}/{year}/{month}")
    public ResponseEntity<?> getMonthlyAttendanceSummary(
            @PathVariable String employeeId,
            @PathVariable String year,
            @PathVariable String month) {
        logger.info("Fetching monthly attendance for employeeId={}, year={}, month={}", employeeId, year, month);

        Employee employee = employeeRepository.findByEmployeeId(employeeId).orElse(null);
        Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days = summaryService.getMonthlyAttendance(employeeId, year, month);
        if (days == null) {
            days = new HashMap<>();
            logger.info("No existing attendance records found for employeeId={}, creating empty map", employeeId);
        }
        List<String> weeklyOffDays = new ArrayList<>();
        if (employee != null && employee.getDepartment() != null) {
            Optional<DepartmentModel> deptOpt = departmentRepository.findByDepartmentId(employee.getDepartment());
            if (deptOpt.isPresent()) {
                DepartmentModel dept = deptOpt.get();
                if (dept.getWeeklyHolidays() != null) {
                    weeklyOffDays = dept.getWeeklyHolidays();
                }
            }
        }
        addWeeklyOffsToDays(employee, year, month, days);
        logger.info("Days after adding weekly offs: {}", days.size());

        Map<String, Double> statusCounts = new HashMap<>();
        for (EmployeeAttendanceSummary.DayAttendanceMeta meta : days.values()) {
            if (meta != null && meta.getStatusCode() != null) {
                statusCounts.put(meta.getStatusCode(), statusCounts.getOrDefault(meta.getStatusCode(), 0.0) + 1.0);
            }
        }
        logger.info("Status counts before leave balance adjustment: {}", statusCounts);

        // Add negative leave balance to LOP count if needed
        int numericMonth = Integer.parseInt(month);
        LeaveBalance leaveBalance = leaveBalanceRepository.findByEmployeeIdAndNumericMonthAndYear(employeeId, numericMonth, Integer.parseInt(year)).orElse(null);
        if (leaveBalance != null) {
            double totalAvailable = leaveBalance.getTotalAvailableBalance();
            logger.info("Leave balance found for employeeId={}, month={}, year={}: totalAvailable={}", employeeId, month, year, totalAvailable);
            if (totalAvailable < 0) {
                double negativeDays = Math.abs(totalAvailable);
                double currentLOP = statusCounts.getOrDefault("LOP", 0.0);
                double newLOP = currentLOP + negativeDays;
                statusCounts.put("LOP", newLOP);
                logger.info("Adding negative leave balance: currentLOP={}, negativeDays={}, newLOP={}", currentLOP, negativeDays, newLOP);
            } else {
                logger.info("Leave balance is not negative: {}", totalAvailable);
            }
        } else {
            logger.info("No leave balance found for employeeId={}, numericMonth={}, year={}", employeeId, numericMonth, year);
        }

        logger.info("Final status counts: {}", statusCounts);

        Map<String, Object> response = new HashMap<>();
        response.put("days", days);
        response.put("statusCounts", statusCounts);
        response.put("weeklyOffDays", weeklyOffDays);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/hr/{companyId}/{year}/{month}")
    public ResponseEntity<?> getCompanyMonthlyAttendance(@PathVariable String companyId, @PathVariable String year, @PathVariable String month) {
        List<Employee> employees = employeeRepository.findByCompanyId(companyId);
        List<String> empIds = new ArrayList<>();
        for (Employee emp : employees) empIds.add(emp.getEmployeeId());
        List<Map<String, Object>> allMonthly = new ArrayList<>();
        Map<String, Integer> statusCounts = new HashMap<>();
        for (Employee emp : employees) {
            Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days = summaryService.getMonthlyAttendance(emp.getEmployeeId(), year, month);
            if (days == null) days = new HashMap<>();
            List<String> weeklyOffDays = new ArrayList<>();
            if (emp.getDepartment() != null) {
                Optional<DepartmentModel> deptOpt = departmentRepository.findByDepartmentId(emp.getDepartment());
                if (deptOpt.isPresent()) {
                    DepartmentModel dept = deptOpt.get();
                    if (dept.getWeeklyHolidays() != null) {
                        weeklyOffDays = dept.getWeeklyHolidays();
                    }
                }
            }
            addWeeklyOffsToDays(emp, year, month, days);
            if (!days.isEmpty()) {
                Map<String, Object> empAttendance = new HashMap<>();
                empAttendance.put("employeeId", emp.getEmployeeId());
                empAttendance.put("days", days);
                empAttendance.put("weeklyOffDays", weeklyOffDays);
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
            Employee emp = employeeRepository.findByEmployeeId(empId).orElse(null);
            Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days = summaryService.getMonthlyAttendance(empId, year, month);
            if (days == null) days = new HashMap<>();
            List<String> weeklyOffDays = new ArrayList<>();
            if (emp != null && emp.getDepartment() != null) {
                Optional<DepartmentModel> deptOpt = departmentRepository.findByDepartmentId(emp.getDepartment());
                if (deptOpt.isPresent()) {
                    DepartmentModel dept = deptOpt.get();
                    if (dept.getWeeklyHolidays() != null) {
                        weeklyOffDays = dept.getWeeklyHolidays();
                    }
                }
            }
            addWeeklyOffsToDays(emp, year, month, days);
            if (!days.isEmpty()) {
                Map<String, Object> empAttendance = new HashMap<>();
                empAttendance.put("employeeId", empId);
                empAttendance.put("days", days);
                empAttendance.put("weeklyOffDays", weeklyOffDays);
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

    // DTO for bulk date attendance update
    public static class BulkDateAttendanceRequest {
        public String date; // yyyy-MM-dd format
        public List<EmployeeStatus> employeeStatuses;
    }

    public static class EmployeeStatus {
        public String employeeId;
        public String statusCode; // e.g. "PR", "AB", etc.
    }

}