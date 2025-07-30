package com.medhir.rest.service.auth;

import com.medhir.rest.config.JwtUtil;
import com.medhir.rest.dto.auth.LoginRequest;
import com.medhir.rest.dto.auth.LoginResponse;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.auth.EmployeeAuth;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.repository.auth.EmployeeAuthRepository;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.service.company.CompanyService;
import com.medhir.rest.service.settings.DepartmentService;
import com.medhir.rest.service.settings.DesignationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import javax.swing.text.html.Option;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeAuthService  {
    private final EmployeeAuthRepository employeeAuthRepository;
    private final EmployeeRoleService employeeRoleService;
    private final EmployeeRepository employeeRepository;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final JwtService jwtService;
    private final CompanyService companyService;
    private final DepartmentService departmentService;
    @Autowired
    private DesignationService designationService;


//    @Override
//    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
//        return employeeAuthRepository.findByEmail(email)
//                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));
//    }

    private String normalizePhoneNumber(String phone) {
        if (phone == null) {
            return "";
        }
        // Remove any non-digit characters and trim
        return phone.replaceAll("[^0-9]", "").trim();
    }

    public LoginResponse authenticate(LoginRequest request) {
        log.info("Attempting authentication for email: {}", request.getEmail());

        // STEP 1: Find employee by email (either personal or official)
        EmployeeModel employee = employeeRepository
                .findByEmailPersonalOrEmailOfficial(request.getEmail(), request.getEmail())
                .orElseThrow(() -> {
                    log.error("No employee found with email: {}", request.getEmail());
                    throw new ResourceNotFoundException("No employee found with email: " + request.getEmail());
                });

        // STEP 2: Try to find auth record by employeeId
        Optional<EmployeeAuth> employeeAuth = employeeAuthRepository.findByEmployeeId(employee.getEmployeeId());

        boolean isFirstTime = false;

        if (employeeAuth.isPresent()) {
            // Auth record exists → match password with encoded auth password
            if (!passwordEncoder.matches(request.getPassword(), employeeAuth.get().getPassword())) {
                throw new BadCredentialsException("Invalid email or password");
            }
        } else {
            // No auth record → match password with employee phone directly
            if (!request.getPassword().equals(employee.getPhone())) {
                throw new BadCredentialsException("Invalid email or password");
            }
            isFirstTime = true;
        }

        // STEP 3: Fetch department and module IDs
        List<String> moduleIds = new ArrayList<>();
        String departmentName = "";
        if (employee.getDepartment() != null && !employee.getDepartment().isEmpty()) {
            var department = departmentService.getDepartmentById(employee.getDepartment());
            departmentName = department.getName();
            if (department.getAssignedModules() != null) {
                department.getAssignedModules().forEach(am -> {
                    if (am.getModuleId() != null && !am.getModuleId().isEmpty()) {
                        moduleIds.add(am.getModuleId());
                    }
                });
            }
        }

        // STEP 4: Fetch roles from designation and employee model
        List<String> roleList = new ArrayList<>();
        if (employee.getDesignation() != null && !employee.getDesignation().isEmpty()) {
            var designation = designationService.getDesignationById(employee.getDesignation());
            if (designation.isManager()) {
                roleList.add("MANAGER");
            }
            if (designation.isAdmin()) {
                roleList.add("ADMIN");
            }
        }

        if (employee.getRoles() != null) {
            for (String role : employee.getRoles()) {
                if (!roleList.contains(role)) {
                    roleList.add(role);
                }
            }
        }

        // STEP 5: Generate token
        String token = jwtService.generateToken(
                employee.getName(),
                employee.getEmailPersonal(),
                employee.getEmployeeId(),
                employee.getCompanyId(),
                moduleIds,
                roleList,
                isFirstTime
        );

        log.info("JWT token generated successfully for employee: {}", employee.getEmployeeId());

        // STEP 6: Return response
        return LoginResponse.builder()
                .token(token)
                .roles(roleList)
                .employeeId(employee.getEmployeeId())
                .isFirstTime(isFirstTime)
                .departmentName(departmentName)
                .moduleIds(moduleIds)
                .build();
    }


//    public void createEmployeeAuth(EmployeeModel employee) {
//        log.info("Creating auth record for employee: {}", employee.getEmployeeId());
//        log.info("Employee phone number: {}", employee.getPhone());
//
//        // Check if auth record already exists
//        if (employeeAuthRepository.findByEmployeeId(employee.getEmployeeId()).isPresent()) {
//            log.warn("Auth record already exists for employee: {}", employee.getEmployeeId());
//            return;
//        }
//
//        // Normalize phone number before encoding
//        String normalizedPhone = normalizePhoneNumber(employee.getPhone());
//        log.info("Normalized phone number: {}", normalizedPhone);
//        String encodedPassword = passwordEncoder.encode(normalizedPhone);
//        log.info("Encoded phone number: {}", encodedPassword);
//
//        // Get roles from employee model
//        Set<String> roles = employee.getRoles();
//        if (roles == null || roles.isEmpty()) {
//            roles = Set.of("EMPLOYEE");
//        }
//        log.info("Setting roles for employee {}: {}", employee.getEmployeeId(), roles);
//
//        EmployeeAuth employeeAuth = EmployeeAuth.builder()
//                .employeeId(employee.getEmployeeId())
//                .email(employee.getEmailPersonal())
//                .password(encodedPassword)
//                .roles(roles)
//                .build();
//
//        employeeAuthRepository.save(employeeAuth);
//        log.info("Auth record created successfully for employee: {}", employee.getEmployeeId());
//    }

    private String generateToken(String email, Set<String> roles) {
        return jwtUtil.generateTokenWithStringRoles(email, roles);
    }

    public EmployeeAuth findByEmployeeId(String employeeId) {
        return employeeAuthRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new UsernameNotFoundException("No auth record found for employee: " + employeeId));
    }

    public void delete(EmployeeAuth auth) {
        employeeAuthRepository.delete(auth);
    }
} 