package com.medhir.Attendance.model.newmodel;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Map;

@Document(collection = "date_wise_attendance")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DateWiseAttendance {

    @Id
    @JsonIgnore
    private String id; // e.g. "attendance_2025_08_03"
    
    private int year;
    private int month;
    private int day;
    
    private Map<String, EmployeeAttendance> employeeAttendance;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmployeeAttendance {
        private Long firstCheckIn; // epoch seconds
        private Long lastCheckOut; // epoch seconds
        private float workingHours;
        private boolean holiday;
        private float leaveUtilized; // 0.0 (default), 1.0 (full day), 0.5 (half day)
        private java.util.List<Activity> activity;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Activity {
        private String updatedBy;
        private Long updatedAt; // epoch seconds
        private String type; // "manual", "regularization", "checkin", "checkout"
        private float hours;
    }

    // Helper method to generate ID
    public static String generateId(int year, int month, int day) {
        return String.format("attendance_%d_%02d_%02d", year, month, day);
    }

    // Helper method to set ID based on date fields
    public void setIdFromDate() {
        this.id = generateId(this.year, this.month, this.day);
    }
}