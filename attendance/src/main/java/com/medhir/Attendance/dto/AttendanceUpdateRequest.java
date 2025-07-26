package com.medhir.Attendance.dto;

import java.util.Map;

// DTO for update request
    public  class AttendanceUpdateRequest {
        public String employeeId;
        public Map<String, String> dateStatusMap; // key: yyyy-MM-dd, value: statusCode (e.g. "PR", "AB")
    }