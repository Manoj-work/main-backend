package com.medhir.Attendance.dto;

import java.util.List;

// DTO for bulk date attendance update
    public class BulkDateAttendanceRequest {
        public String date; // yyyy-MM-dd format
        public List<EmployeeStatus> employeeStatuses;
    }