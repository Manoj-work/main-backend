package com.medhir.Attendance.dto.newmodel;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompanyMonthlyAttendanceResponse {
    
    private List<EmployeeMonthlyAttendance> monthlyAttendance;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmployeeMonthlyAttendance {
        private String employeeId;
        private String employeeName;
        private String departmentName;
        private int paidDays;
        private Map<String, DayAttendanceStatus> days;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DayAttendanceStatus {
        private String statusCode; // "P", "L", "P/A", "A", "P/L", "H", "NA"
    }
} 