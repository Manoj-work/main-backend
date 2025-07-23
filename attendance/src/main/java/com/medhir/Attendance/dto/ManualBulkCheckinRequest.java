package com.medhir.Attendance.dto;

import lombok.Data;
import java.util.List;

@Data
public class ManualBulkCheckinRequest {
    private List<String> employeeIds;
    private List<String> presentDates; // yyyy-MM-dd
    private List<String> absentDates; // yyyy-MM-dd
}
