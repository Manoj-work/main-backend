package com.medhir.Attendance.dto.newmodel;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeAttendanceResponse {
    
    private String firstCheckIn; // formatted date
    private String lastCheckOut; // formatted date
    private float workingHours;
    private boolean holiday;
    private float leaveUtilized;
    private List<ActivityResponse> activity;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityResponse {
        private String updatedBy;
        private String updatedAt; // formatted date
        private String type;
        private float hours;
    }
} 