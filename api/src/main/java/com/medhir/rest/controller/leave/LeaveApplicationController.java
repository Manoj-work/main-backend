package com.medhir.rest.controller.leave;

import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.dto.leave.LeaveWithEmployeeDetails;
import com.medhir.rest.dto.leave.UpdateLeaveStatusRequest;
import com.medhir.rest.model.leave.LeaveModel;
import com.medhir.rest.service.auth.JwtService;
import com.medhir.rest.service.leave.LeaveApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/leave")
public class LeaveApplicationController {

    @Autowired
    private LeaveApplicationService leaveApplicationService;
    @Autowired
    private JwtService jwtService;

    @PostMapping("/apply")
    public ResponseEntity<?> applyLeave(@Valid @RequestBody LeaveModel request) {
        try {
            // Validate leave dates
            if (request.getLeaveDates() == null || request.getLeaveDates().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Leave dates cannot be empty"));
            }

            // Validate leave type for regular leave
//            if ("Leave".equals(request.getLeaveName()) && (request.getLeaveType() == null || request.getLeaveType().isEmpty())) {
//                return ResponseEntity.badRequest().body(Map.of("error", "Leave type is required for regular leave"));
//            }

            LeaveModel leave = leaveApplicationService.applyLeave(request);
            return ResponseEntity.ok(Map.of(
                    "message", "Leave application submitted successfully",
                    "leaveId", leave.getLeaveId()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/update-status")
    public ResponseEntity<?> updateLeaveStatus(@RequestBody UpdateLeaveStatusRequest request) {
        try {
            LeaveModel leave = leaveApplicationService.updateLeaveStatus(request);
            return ResponseEntity.ok(Map.of(
                    "message", "Leave status updated successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{leaveId}")
    public ResponseEntity<?> getLeaveById(@PathVariable String leaveId) {
        try {
            LeaveModel leave = leaveApplicationService.getLeaveByLeaveId(leaveId);
            return ResponseEntity.ok(leave);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/status/{companyId}/{status}")
    public ResponseEntity<?> getLeavesByStatus(
            @PathVariable String companyId,
            @PathVariable String status,
            HttpServletRequest request
    ) {
        try {
            String token = request.getHeader("Authorization").substring(7); // remove "Bearer "
            String employeeId = jwtService.extractEmployeeId(token);
            List<String> roles = jwtService.extractRoles(token);

            List<LeaveWithEmployeeDetails> leaves = leaveApplicationService.getLeavesByStatus(companyId, status, employeeId, roles);

            return ResponseEntity.ok(Map.of(
                    "count", leaves.size(),
                    "leaves", leaves
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }


    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<?> getLeavesByEmployeeId(@PathVariable String employeeId) {
        try {
            List<LeaveModel> leaves = leaveApplicationService.getLeavesByEmployeeId(employeeId);
            return ResponseEntity.ok(leaves);
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}