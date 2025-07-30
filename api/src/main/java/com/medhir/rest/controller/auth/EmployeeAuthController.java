package com.medhir.rest.controller.auth;

import com.medhir.rest.dto.auth.LoginRequest;
import com.medhir.rest.dto.auth.LoginResponse;
import com.medhir.rest.dto.auth.PasswordChangeRequest;
import com.medhir.rest.dto.auth.SetPasswordRequest;
import com.medhir.rest.service.auth.EmployeeAuthService;
import com.medhir.rest.service.auth.PasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class EmployeeAuthController {

    private final EmployeeAuthService employeeAuthService;
    private final PasswordService passwordService;


    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        LoginResponse response = employeeAuthService.authenticate(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/password/change/{employeeId}")
    public ResponseEntity<Map<String, String>> changePassword(
            @PathVariable String employeeId,
            @Valid @RequestBody PasswordChangeRequest request) {
        passwordService.changePassword(employeeId, request);
        return ResponseEntity.ok(Map.of("message", "Password has been changed successfully"));
    }



    @PostMapping("/password/set/{employeeId}")
    public ResponseEntity<Map<String, String>> setPassword(
            @PathVariable String employeeId,
            @Valid @RequestBody SetPasswordRequest request) {
        passwordService.setPassword(employeeId, request);
        return ResponseEntity.ok(Map.of("message", "Password has been set successfully"));
    }

}