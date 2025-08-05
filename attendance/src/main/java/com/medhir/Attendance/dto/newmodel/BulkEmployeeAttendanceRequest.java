package com.medhir.Attendance.dto.newmodel;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BulkEmployeeAttendanceRequest {
    private String employeeId;
    private Map<String, String> dateStatusMap; // Format: {"2025-07-29": "A", "2025-07-24": "P"}
} 