package com.medhir.rest.model.leave;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Document(collection = "leave-balances")
public class LeaveBalance {
    @Id
    @JsonIgnore
    private String id;
    private String employeeId;
    private String month;
    private int numericMonth; // For sorting (1-12)
    private int year;

    // Leaves earned in this month
    private float leavesEarnedInThisMonth;
    
    // Comp-off earned in this month
    private float compOffEarnedInThisMonth;

    // Leaves carry forwarded from previous month
    private float leavesCarryForwardedFromPreviousMonth;
    
    // Comp-off carry forwarded from previous month
    private float compOffCarryForwardedFromPreviousMonth;

    // Leaves taken in this month
    private float leavesTakenInThisMonth;

    @CreatedDate
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Kolkata")
    private LocalDateTime createdAt;

    @LastModifiedDate
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Kolkata")
    private LocalDateTime updatedAt;

    // Computed field for total available balance
    public float getTotalAvailableBalance() {
        float totalEarned = leavesEarnedInThisMonth + compOffEarnedInThisMonth;
        float totalCarryForwarded = leavesCarryForwardedFromPreviousMonth + compOffCarryForwardedFromPreviousMonth;
        return totalEarned + totalCarryForwarded - leavesTakenInThisMonth;
    }
} 