package com.medhir.rest.controller.leave;
import com.medhir.rest.dto.leave.LeaveWithEmployeeDetails;
import com.medhir.rest.dto.leave.UpdateLeaveStatusRequest;
import com.medhir.rest.model.leave.LeaveModel;
import com.medhir.rest.service.auth.JwtService;
import com.medhir.rest.service.leave.LeaveApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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
            @AuthenticationPrincipal Jwt jwt
    ) {
        String employeeId = jwtService.extractEmployeeId(jwt);
        List<String> roles = jwtService.extractRoles(jwt);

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