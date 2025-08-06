package com.medhir.Attendance.exception;

public class AttendanceUpdateException extends RuntimeException {
    
    public AttendanceUpdateException(String message) {
        super(message);
    }
    
    public AttendanceUpdateException(String message, Throwable cause) {
        super(message, cause);
    }
} 