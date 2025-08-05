package com.medhir.Attendance.dto.newmodel;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ManualAttendanceRequest {
    private int year;
    private int month;
    private int day;
    private String employeeId;
    private String updatedBy;
    private float hours;
} 