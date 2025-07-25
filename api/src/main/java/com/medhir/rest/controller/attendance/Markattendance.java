package com.medhir.rest.controller.attendance;

import com.medhir.rest.dto.attendance.AttendanceUpdateRequest;
import com.medhir.rest.service.attendance.AttendanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class Markattendance {

    @Autowired
    AttendanceService summaryService;

    @PostMapping("/update")
    public ResponseEntity<?> updateAttendanceSummary(@RequestBody AttendanceUpdateRequest request) {
        try {
            summaryService.updateAttendanceSummary(request.employeeId, request.dateStatusMap);
            return ResponseEntity.ok("Attendance summary updated successfully");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
