package com.medhir.Attendance.dto.newmodel;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeMonthlyAttendanceResponse {
    
    private Map<String, Double> statusCounts;
    private Map<String, DayAttendanceStatus> days;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DayAttendanceStatus {
        private String statusCode; // "P", "L", "P/A", "A", "P/L", "H", "NA"
    }
} 