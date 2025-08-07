package com.medhir.rest.exception;

public class PayrollGenerationException extends RuntimeException {
    
    public PayrollGenerationException(String message) {
        super(message);
    }
    
    public PayrollGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
} 