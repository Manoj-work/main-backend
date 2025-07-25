package com.medhir.rest.service.attendance;

import com.medhir.rest.model.attendance.EmployeeAttendanceSummary;
import com.medhir.rest.repository.attendance.EmployeeAttendanceSummaryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Service
public class AttendanceService {

    @Autowired
    EmployeeAttendanceSummaryRepository summaryRepository;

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
}
