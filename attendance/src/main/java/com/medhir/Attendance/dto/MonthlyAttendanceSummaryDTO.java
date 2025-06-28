package com.medhir.Attendance.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Setter
@Getter
public class MonthlyAttendanceSummaryDTO {
    // Getters and setters
    private List<LocalDate> presentDates;
    private List<LocalDate> fullLeaveDates;
    private List<LocalDate> halfDayLeaveDates;
    private List<LocalDate> fullCompoffDates;
    private List<LocalDate> halfCompoffDates;
    private List<LocalDate> weeklyOffDates;
    private List<LocalDate> absentDates;

}