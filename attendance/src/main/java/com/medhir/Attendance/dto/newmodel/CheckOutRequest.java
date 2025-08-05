package com.medhir.Attendance.dto.newmodel;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CheckOutRequest {
    private int year;
    private int month;
    private int day;
    private String employeeId;
    private String updatedBy;
    private Long checkOutTimeEpoch;
} 