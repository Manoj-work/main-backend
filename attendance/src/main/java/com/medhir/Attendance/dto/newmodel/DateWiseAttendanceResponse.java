package com.medhir.Attendance.dto.newmodel;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DateWiseAttendanceResponse {

    @JsonIgnore
    private String id; // e.g. "attendance_2025_08_03"
    
    private int year;
    private int month;
    private int day;
    
    private Map<String, EmployeeAttendanceResponse> employeeAttendance;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmployeeAttendanceResponse {
        private String firstCheckIn; // readable timestamp
        private String lastCheckOut; // readable timestamp
        private float workingHours;
        private boolean holiday;
        private float leaveUtilized;
        private java.util.List<ActivityResponse> activity;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityResponse {
        private String updatedBy;
        private String updatedAt; // readable timestamp
        private String type; // "manual", "regularization", "checkin", "checkout"
        private float hours;
    }

    // Helper method to convert epoch to readable timestamp
    public static String epochToReadableTimestamp(Long epochSeconds) {
        if (epochSeconds == null) return null;
        
        ZoneId zoneId = ZoneId.of("Asia/Kolkata");
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                .withZone(zoneId);
        
        return formatter.format(Instant.ofEpochSecond(epochSeconds));
    }

    // Helper method to convert epoch to date components
    public static DateComponents epochToDateComponents(Long epochSeconds) {
        if (epochSeconds == null) return null;
        
        ZoneId zoneId = ZoneId.of("Asia/Kolkata");
        Instant instant = Instant.ofEpochSecond(epochSeconds);
        java.time.ZonedDateTime zonedDateTime = instant.atZone(zoneId);
        
        return new DateComponents(
            zonedDateTime.getYear(),
            zonedDateTime.getMonthValue(),
            zonedDateTime.getDayOfMonth(),
            zonedDateTime.getHour(),
            zonedDateTime.getMinute(),
            zonedDateTime.getSecond()
        );
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DateComponents {
        private int year;
        private int month;
        private int day;
        private int hour;
        private int minute;
        private int second;
    }
} 