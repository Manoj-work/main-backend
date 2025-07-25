package com.medhir.Attendance.service;

import com.medhir.Attendance.model.EmployeeAttendanceSummary;
import com.medhir.Attendance.model.EmployeeAttendanceSummary.DayAttendanceMeta;
import com.medhir.Attendance.model.EmployeeAttendanceSummary.MonthAttendance;
import com.medhir.Attendance.model.EmployeeAttendanceSummary.YearAttendance;
import com.medhir.Attendance.repository.EmployeeAttendanceSummaryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Service
public class EmployeeAttendanceSummaryService {

    @Autowired
    private EmployeeAttendanceSummaryRepository summaryRepository;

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

    public java.util.List<EmployeeAttendanceSummary> getAttendanceSummariesForEmployees(java.util.List<String> employeeIds) {
        return summaryRepository.findByEmployeeIdIn(employeeIds);
    }

    public java.util.Map<String, Integer> getStatusCounts(EmployeeAttendanceSummary summary) {
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        if (summary == null || summary.getYears() == null) return counts;
        for (EmployeeAttendanceSummary.YearAttendance year : summary.getYears().values()) {
            if (year == null || year.getMonths() == null) continue;
            for (EmployeeAttendanceSummary.MonthAttendance month : year.getMonths().values()) {
                if (month == null || month.getDays() == null) continue;
                for (EmployeeAttendanceSummary.DayAttendanceMeta day : month.getDays().values()) {
                    if (day == null || day.getStatusCode() == null) continue;
                    counts.put(day.getStatusCode(), counts.getOrDefault(day.getStatusCode(), 0) + 1);
                }
            }
        }
        return counts;
    }

    public java.util.Map<String, Integer> getStatusCountsForSummaries(java.util.List<EmployeeAttendanceSummary> summaries) {
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        for (EmployeeAttendanceSummary summary : summaries) {
            java.util.Map<String, Integer> single = getStatusCounts(summary);
            for (java.util.Map.Entry<String, Integer> entry : single.entrySet()) {
                counts.put(entry.getKey(), counts.getOrDefault(entry.getKey(), 0) + entry.getValue());
            }
        }
        return counts;
    }
} 