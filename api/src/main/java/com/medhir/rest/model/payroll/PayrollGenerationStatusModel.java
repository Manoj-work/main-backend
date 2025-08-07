package com.medhir.rest.model.payroll;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "payroll_generation_status")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayrollGenerationStatusModel {

    @Id
    private String id;

    private String companyId;
    private int year;
    private int month;
    
    private String status; // "IN_PROGRESS", "COMPLETED", "FAILED"
    private int totalEmployees;
    private int successfulGenerations;
    private int failedGenerations;
    
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    
    private String errorMessage; // If status is FAILED
    private List<String> failedEmployeeIds; // List of failed employee IDs
    private List<String> failureReasons; // List of failure reasons
    
    // Helper method to generate unique ID
    public static String generateId(String companyId, int year, int month) {
        return String.format("payroll_status_%s_%d_%d", companyId, year, month);
    }
} 