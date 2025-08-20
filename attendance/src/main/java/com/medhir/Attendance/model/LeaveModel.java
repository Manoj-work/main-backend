package com.medhir.Attendance.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.List;

@Document(collection = "leaves")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LeaveModel {
    
    @Id
    @JsonIgnore
    private String id;
    
    private String leaveId;
    private String employeeId;
    private String companyId;
    private String leaveName;
    private String status; // "Pending", "Approved", "Rejected"
    private List<LocalDate> leaveDates;
    private String shiftType; // "FULL_DAY", "FIRST_HALF", "SECOND_HALF"
    private String reason;
    private String remarks;
} 