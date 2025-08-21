package com.medhir.Attendance.exception;

/**
 * Exception thrown when attempting to update attendance during a frozen payroll period
 */
public class PayrollFreezeException extends RuntimeException {
    
    public PayrollFreezeException(String message) {
        super(message);
    }
    
    public PayrollFreezeException(String message, Throwable cause) {
        super(message, cause);
    }
}
