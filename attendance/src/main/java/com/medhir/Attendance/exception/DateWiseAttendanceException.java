package com.medhir.Attendance.exception;

public class DateWiseAttendanceException extends RuntimeException {
    
    public DateWiseAttendanceException(String message) {
        super(message);
    }
    
    public DateWiseAttendanceException(String message, Throwable cause) {
        super(message, cause);
    }
} 