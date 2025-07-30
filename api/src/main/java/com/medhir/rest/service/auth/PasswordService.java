package com.medhir.rest.service.auth;

import com.medhir.rest.dto.auth.PasswordChangeRequest;
import com.medhir.rest.dto.auth.SetPasswordRequest;
import com.medhir.rest.model.auth.EmployeeAuth;
import com.medhir.rest.repository.auth.EmployeeAuthRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.module.ResolutionException;

@Service
@RequiredArgsConstructor
public class PasswordService {
    private final EmployeeAuthRepository employeeAuthRepository;
    private final PasswordEncoder passwordEncoder;

    public void changePassword(String employeeId, PasswordChangeRequest request) {
        EmployeeAuth employeeAuth = employeeAuthRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResolutionException("Employee not found"));

        // Verify current password
        if (!passwordEncoder.matches(request.getCurrentPassword(), employeeAuth.getPassword())) {
            throw new BadCredentialsException("Current password is incorrect");
        }

        // Update password and set flag
        employeeAuth.setPassword(passwordEncoder.encode(request.getNewPassword()));
        employeeAuthRepository.save(employeeAuth);
    }


    public void setPassword(String employeeId, SetPasswordRequest request) {
        boolean exists = employeeAuthRepository.findByEmployeeId(employeeId).isPresent();
        if (exists) {
            throw new IllegalStateException("Password is already set for this employee");
        }

        EmployeeAuth auth = EmployeeAuth.builder()
                .employeeId(employeeId)
                .password(passwordEncoder.encode(request.getNewPassword()))
                .build();

        employeeAuthRepository.save(auth);
    }


} 