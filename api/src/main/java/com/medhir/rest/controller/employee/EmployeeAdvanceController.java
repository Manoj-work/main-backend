package com.medhir.rest.controller.employee;

import com.medhir.rest.dto.employee.EmployeeAdvanceRequestDTO;
import com.medhir.rest.dto.employee.EmployeeAdvanceResponseDTO;
import com.medhir.rest.service.employee.EmployeeAdvanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employee-advances")
@RequiredArgsConstructor
@Slf4j
public class EmployeeAdvanceController {

    private final EmployeeAdvanceService employeeAdvanceService;

    @PostMapping("/create")
    public ResponseEntity<EmployeeAdvanceResponseDTO> createAdvance(
            @Valid @RequestBody EmployeeAdvanceRequestDTO requestDTO) {
        log.info("Received request to create advance for employee {} month {}-{}", 
                 requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear());
        
        EmployeeAdvanceResponseDTO response = employeeAdvanceService.createAdvance(requestDTO);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/update")
    public ResponseEntity<EmployeeAdvanceResponseDTO> updateAdvance(
            @Valid @RequestBody EmployeeAdvanceRequestDTO requestDTO) {
        log.info("Received request to update advance for employee {} month {}-{}", 
                 requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear());
        
        EmployeeAdvanceResponseDTO response = employeeAdvanceService.updateAdvance(requestDTO);
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/company/{companyId}/month/{month}/year/{year}")
    public ResponseEntity<List<EmployeeAdvanceResponseDTO>> getAllAdvancesForCompanyAndMonth(
            @PathVariable String companyId,
            @PathVariable int month,
            @PathVariable int year) {
        log.info("Received request to fetch all advances for company {} month {}-{}", companyId, month, year);
        
        List<EmployeeAdvanceResponseDTO> advances = employeeAdvanceService.getAllAdvancesForCompanyAndMonth(companyId, month, year);
        
        return ResponseEntity.ok(advances);
    }

    @GetMapping("/employee/{employeeId}/month/{month}/year/{year}")
    public ResponseEntity<EmployeeAdvanceResponseDTO> getAdvanceForEmployee(
            @PathVariable String employeeId,
            @PathVariable int month,
            @PathVariable int year) {
        log.info("Received request to fetch advance for employee {} month {}-{}", employeeId, month, year);
        
        EmployeeAdvanceResponseDTO advance = employeeAdvanceService.getAdvanceForEmployee(employeeId, month, year);
        
        return ResponseEntity.ok(advance);
    }


}
