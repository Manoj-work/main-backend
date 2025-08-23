package com.medhir.Attendance.controller;

import com.medhir.Attendance.service.DailyAttendanceProcessingService;
import com.medhir.Attendance.service.HolidayAttendanceProcessingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/attendance/daily")
@Slf4j
public class ProcessAttendanceController {

    @Autowired
    private DailyAttendanceProcessingService dailyAttendanceProcessingService;

    @Autowired
    private HolidayAttendanceProcessingService holidayAttendanceProcessingService;

    /**
     * Manually trigger daily attendance processing for a specific date
     */
    @PostMapping("/process/{date}")
    public ResponseEntity<String> processDailyAttendance(@PathVariable String date) {
        try {
            LocalDate targetDate = LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE);
            log.info("Manually triggering daily attendance processing for date: {}", targetDate);
            
            dailyAttendanceProcessingService.processAttendanceForDate(targetDate);
            
            return ResponseEntity.ok("Daily attendance processing completed for date: " + targetDate);
            
        } catch (Exception e) {
            log.error("Error in manual daily attendance processing: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                .body("Error processing daily attendance: " + e.getMessage());
        }
    }

    /**
     * Manually trigger daily attendance processing for yesterday
     */
    @PostMapping("/process-yesterday")
    public ResponseEntity<String> processYesterdayAttendance() {
        try {
            LocalDate yesterday = LocalDate.now().minusDays(1);
            log.info("Manually triggering daily attendance processing for yesterday: {}", yesterday);
            
            dailyAttendanceProcessingService.processAttendanceForDate(yesterday);
            
            return ResponseEntity.ok("Daily attendance processing completed for yesterday: " + yesterday);
            
        } catch (Exception e) {
            log.error("Error in manual yesterday attendance processing: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                .body("Error processing yesterday attendance: " + e.getMessage());
        }
    }

    /**
     * Process attendance for a specific employee on a specific date
     */
    @PostMapping("/process-employee/{employeeId}/{date}")
    public ResponseEntity<String> processEmployeeAttendance(
            @PathVariable String employeeId,
            @PathVariable String date) {
        try {
            LocalDate targetDate = LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE);
            log.info("Processing attendance for employee {} on date: {}", employeeId, targetDate);
            
            boolean processed = dailyAttendanceProcessingService.processEmployeeAttendance(employeeId, targetDate);
            
            if (processed) {
                return ResponseEntity.ok("Attendance processing completed for employee " + employeeId + " on date: " + targetDate);
            } else {
                return ResponseEntity.ok("No attendance data found for employee " + employeeId + " on date: " + targetDate);
            }
            
        } catch (Exception e) {
            log.error("Error processing attendance for employee {} on date {}: {}", 
                     employeeId, date, e.getMessage());
            return ResponseEntity.internalServerError()
                .body("Error processing employee attendance: " + e.getMessage());
        }
    }

    /**
     * Process attendance for all employees of a specific company for a given month
     */
    @PostMapping("/process-company-month/{companyId}/{year}/{month}")
    public ResponseEntity<String> processCompanyAttendanceForMonth(
            @PathVariable String companyId,
            @PathVariable int year,
            @PathVariable int month) {
        try {
            log.info("Processing attendance for company {} for month {}-{}", companyId, year, month);
            
            // Validate month
            if (month < 1 || month > 12) {
                return ResponseEntity.badRequest()
                    .body("Invalid month. Month must be between 1 and 12.");
            }

            
            dailyAttendanceProcessingService.processCompanyAttendanceForMonth(companyId, year, month);
            
            return ResponseEntity.ok("Attendance processing completed for company " + companyId + 
                                   " for month " + month + "/" + year);
            
        } catch (Exception e) {
            log.error("Error processing attendance for company {} month {}-{}: {}", 
                     companyId, year, month, e.getMessage());
            return ResponseEntity.internalServerError()
                .body("Error processing company attendance: " + e.getMessage());
        }
    }

    /**
     * Process holiday attendance for all employees of a specific company for a given month
     */
    @PostMapping("/process-holiday-attendance/{companyId}/{year}/{month}")
    public ResponseEntity<String> processHolidayAttendance(
            @PathVariable String companyId,
            @PathVariable int year,
            @PathVariable int month) {
        try {
            log.info("Processing holiday attendance for company {} for month {}-{}", companyId, year, month);
            
            // Validate month
            if (month < 1 || month > 12) {
                return ResponseEntity.badRequest()
                    .body("Invalid month. Month must be between 1 and 12.");
            }

            HolidayAttendanceProcessingService.HolidayProcessingResult result = 
                holidayAttendanceProcessingService.processHolidayAttendance(companyId, year, month);
            
            String responseMessage = String.format("Holiday attendance processing completed for company %s. %s", 
                companyId, result.getMessage());
            
            return ResponseEntity.ok(responseMessage);
            
        } catch (Exception e) {
            log.error("Error processing holiday attendance for company {} month {}-{}: {}", 
                     companyId, year, month, e.getMessage());
            return ResponseEntity.internalServerError()
                .body("Error processing holiday attendance: " + e.getMessage());
        }
    }
}