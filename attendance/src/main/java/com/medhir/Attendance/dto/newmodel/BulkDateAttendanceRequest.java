package com.medhir.Attendance.dto.newmodel;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BulkDateAttendanceRequest {
    private String date; // Format: "2025-07-25"
    private List<EmployeeStatus> employeeStatuses;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmployeeStatus {
        private String employeeId;
        private String statusCode; // "P", "P/A", "A"
    }
} 