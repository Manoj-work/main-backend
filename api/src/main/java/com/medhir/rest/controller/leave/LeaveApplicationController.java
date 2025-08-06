package com.medhir.rest.controller.leave;

import com.medhir.rest.exception.BadRequestException;
import com.medhir.rest.exception.PermissionDeniedException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.dto.leave.LeaveWithEmployeeDetails;
import com.medhir.rest.dto.leave.UpdateLeaveStatusRequest;
import com.medhir.rest.model.leave.LeaveModel;
import com.medhir.rest.service.auth.JwtService;
import com.medhir.rest.service.leave.LeaveApplicationService;
import com.medhir.rest.service.leave.LeaveApplicationValidationService;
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
    @Autowired
    private LeaveApplicationValidationService validationService;

    @PostMapping("/apply")
    public ResponseEntity<?> applyLeave(@Valid @RequestBody LeaveModel request) {
        LeaveModel leave = leaveApplicationService.applyLeave(request);
        return ResponseEntity.ok(Map.of(
                "message", "Leave application submitted successfully",
                "leaveId", leave.getLeaveId()));
    }

    @PutMapping("/update-status")
    public ResponseEntity<?> updateLeaveStatus(@RequestBody UpdateLeaveStatusRequest request) {
        LeaveModel leave = leaveApplicationService.updateLeaveStatus(request);
        return ResponseEntity.ok(Map.of(
                "message", "Leave status updated successfully"));
    }

    @GetMapping("/{leaveId}")
    public ResponseEntity<?> getLeaveById(@PathVariable String leaveId) {
        LeaveModel leave = leaveApplicationService.getLeaveByLeaveId(leaveId);
        return ResponseEntity.ok(leave);
    }

    @GetMapping("/status/{companyId}/{status}")
    public ResponseEntity<?> getLeavesByStatus(
            @PathVariable String companyId,
            @PathVariable String status,
            HttpServletRequest request
    ) {
        String token = request.getHeader("Authorization").substring(7); // remove "Bearer "
        String employeeId = jwtService.extractEmployeeId(token);
        List<String> roles = jwtService.extractRoles(token);

        List<LeaveWithEmployeeDetails> leaves = leaveApplicationService.getLeavesByStatus(companyId, status, employeeId, roles);

        return ResponseEntity.ok(Map.of(
                "count", leaves.size(),
                "leaves", leaves
        ));
    }

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<?> getLeavesByEmployeeId(@PathVariable String employeeId) {
        List<LeaveModel> leaves = leaveApplicationService.getLeavesByEmployeeId(employeeId);
        return ResponseEntity.ok(leaves);
    }
}