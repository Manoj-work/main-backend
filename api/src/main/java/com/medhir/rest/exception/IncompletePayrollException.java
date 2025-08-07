package com.medhir.rest.exception;

import java.util.List;

public class IncompletePayrollException extends RuntimeException {
    
    private List<String> failedEmployeeIds;
    private List<String> failureReasons;
    
    public IncompletePayrollException(String message) {
        super(message);
    }
    
    public IncompletePayrollException(String message, Throwable cause) {
        super(message, cause);
    }
    
    public IncompletePayrollException(String message, List<String> failedEmployeeIds, List<String> failureReasons) {
        super(message);
        this.failedEmployeeIds = failedEmployeeIds;
        this.failureReasons = failureReasons;
    }
    
    public List<String> getFailedEmployeeIds() {
        return failedEmployeeIds;
    }
    
    public List<String> getFailureReasons() {
        return failureReasons;
    }
} 