package com.medhir.rest.service.attendance;

import com.medhir.rest.model.attendance.AttendanceSummaryModel;
import com.medhir.rest.repository.attendance.AttendanceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@Service
public class AttendanceService {

    @Autowired
    AttendanceRepository summaryRepository;

    public void updateAttendanceSummary(String employeeId, Map<String, String> dateStatusMap,String leaveId) {
        String summaryId = "summary_" + employeeId;
        AttendanceSummaryModel summary = summaryRepository.findById(summaryId).orElse(
                new AttendanceSummaryModel(summaryId, employeeId, new HashMap<>())
        );
        for (Map.Entry<String, String> entry : dateStatusMap.entrySet()) {
            String dateStr = entry.getKey(); // yyyy-MM-dd
            String statusCode = entry.getValue();
            // Validate status code
            AttendanceSummaryModel.AttendanceStatus.fromCode(statusCode); // throws if invalid
            LocalDate date = LocalDate.parse(dateStr);
            String year = String.valueOf(date.getYear());
            String month = String.valueOf(date.getMonthValue());
            String day = String.valueOf(date.getDayOfMonth());

            summary.getYears().putIfAbsent(year, new AttendanceSummaryModel.YearAttendance(new HashMap<>()));
            AttendanceSummaryModel.YearAttendance yearAttendance = summary.getYears().get(year);
            yearAttendance.getMonths().putIfAbsent(month, new AttendanceSummaryModel.MonthAttendance(new HashMap<>()));
            AttendanceSummaryModel.MonthAttendance monthAttendance = yearAttendance.getMonths().get(month);
            monthAttendance.getDays().put(day, new AttendanceSummaryModel.DayAttendanceMeta(statusCode, leaveId));

        }
        summaryRepository.save(summary);
    }
}
