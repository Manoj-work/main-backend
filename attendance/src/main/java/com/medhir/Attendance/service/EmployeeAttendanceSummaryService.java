package com.medhir.Attendance.service;

import com.medhir.Attendance.model.EmployeeAttendanceSummary;
import com.medhir.Attendance.model.LeaveBalance;
import com.medhir.Attendance.repository.EmployeeAttendanceSummaryRepository;
import com.medhir.Attendance.repository.LeaveBalanceRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class EmployeeAttendanceSummaryService {

    @Autowired
    private EmployeeAttendanceSummaryRepository summaryRepository;

    @Autowired
    private LeaveBalanceRepository leaveBalanceRepository;


    public void updateAttendanceSummary(String employeeId, Map<String, String> dateStatusMap) {
        String summaryId = "summary_" + employeeId;
        EmployeeAttendanceSummary summary = summaryRepository.findById(summaryId).orElse(
                new EmployeeAttendanceSummary(summaryId, employeeId, new HashMap<>())
        );
        for (Map.Entry<String, String> entry : dateStatusMap.entrySet()) {
            String dateStr = entry.getKey(); // yyyy-MM-dd
            String statusCode = entry.getValue();
            // Validate status code
            EmployeeAttendanceSummary.AttendanceStatus.fromCode(statusCode); // throws if invalid
            LocalDate date = LocalDate.parse(dateStr);
            String year = String.valueOf(date.getYear());
            String month = String.valueOf(date.getMonthValue());
            String day = String.valueOf(date.getDayOfMonth());

            summary.getYears().putIfAbsent(year, new EmployeeAttendanceSummary.YearAttendance(new HashMap<>()));
            EmployeeAttendanceSummary.YearAttendance yearAttendance = summary.getYears().get(year);
            yearAttendance.getMonths().putIfAbsent(month, new EmployeeAttendanceSummary.MonthAttendance(new HashMap<>()));
            EmployeeAttendanceSummary.MonthAttendance monthAttendance = yearAttendance.getMonths().get(month);
            monthAttendance.getDays().put(day, new EmployeeAttendanceSummary.DayAttendanceMeta(statusCode));
        }
        summaryRepository.save(summary);
    }

    public EmployeeAttendanceSummary getAttendanceSummary(String employeeId) {
        String summaryId = "summary_" + employeeId;
        return summaryRepository.findById(summaryId).orElse(null);
    }

    public Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> getMonthlyAttendance(String employeeId, String year, String month) {
        String summaryId = "summary_" + employeeId;
        EmployeeAttendanceSummary summary = summaryRepository.findById(summaryId).orElse(null);
        if (summary == null) return null;
        EmployeeAttendanceSummary.YearAttendance yearAttendance = summary.getYears().get(year);
        if (yearAttendance == null) return null;
        EmployeeAttendanceSummary.MonthAttendance monthAttendance = yearAttendance.getMonths().get(month);
        if (monthAttendance == null) return null;
        return monthAttendance.getDays();
    }

    public List<EmployeeAttendanceSummary> getAttendanceSummariesForEmployees(List<String> employeeIds) {
        return summaryRepository.findByEmployeeIdIn(employeeIds);
    }

    public Map<String, Integer> getStatusCounts(EmployeeAttendanceSummary summary, String year, String month) {
        Map<String, Integer> counts = new HashMap<>();
        if (summary == null || summary.getYears() == null) return counts;
        for (EmployeeAttendanceSummary.YearAttendance yearAtt : summary.getYears().values()) {
            if (yearAtt == null || yearAtt.getMonths() == null) continue;
            for (EmployeeAttendanceSummary.MonthAttendance monthAtt : yearAtt.getMonths().values()) {
                if (monthAtt == null || monthAtt.getDays() == null) continue;
                for (EmployeeAttendanceSummary.DayAttendanceMeta day : monthAtt.getDays().values()) {
                    if (day == null || day.getStatusCode() == null) continue;
                    counts.put(day.getStatusCode(), counts.getOrDefault(day.getStatusCode(), 0) + 1);
                }
            }
        }
        // Add LOP from negative leave balance for the month
        if (summary != null && summary.getEmployeeId() != null && year != null && month != null) {
            LeaveBalance leaveBalance = leaveBalanceRepository.findByEmployeeIdAndMonthAndYear(summary.getEmployeeId(), month, Integer.parseInt(year)).orElse(null);
            if (leaveBalance != null) {
                double totalAvailable = leaveBalance.getTotalAvailableBalance();
                log.info("Leave balance for empId={}, month={}, year={}: {}", summary.getEmployeeId(), month, year, totalAvailable);
                if (totalAvailable < 0) {
                    int negativeDays = (int)Math.ceil(Math.abs(totalAvailable));
                    log.info("Adding {} to LOP count due to negative leave balance", negativeDays);
                    counts.put("LOP", counts.getOrDefault("LOP", 0) + negativeDays);
                }
            } else {
                log.info("No leave balance found for empId={}, month={}, year={}", summary.getEmployeeId(), month, year);
            }
        }
        log.info("Final LOP count for empId={}, month={}, year={}: {}", summary != null ? summary.getEmployeeId() : null, month, year, counts.getOrDefault("LOP", 0));
        return counts;
    }

} 