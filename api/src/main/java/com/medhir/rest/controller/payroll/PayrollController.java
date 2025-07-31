package com.medhir.rest.controller.payroll;

import com.medhir.rest.dto.payroll.PayrollRequestDTO;
import com.medhir.rest.dto.payroll.PayrollResponseDTO;
import com.medhir.rest.service.payroll.PayrollService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
@RequiredArgsConstructor
public class PayrollController {

    private final PayrollService payrollService;

    @PostMapping("/generate")
    public ResponseEntity<String> generatePayroll(@Valid @RequestBody PayrollRequestDTO requestDTO) {
        payrollService.generatePayroll(requestDTO);
        return ResponseEntity.ok("Payroll generated successfully.");
    }

    @GetMapping("/view")
    public ResponseEntity<List<PayrollResponseDTO>> getPayrolls(
        @RequestParam String companyId,
        @RequestParam int year,
        @RequestParam int month,
        @RequestParam List<String> employeeIds) {

        return ResponseEntity.ok(
            payrollService.getPayrolls(companyId, year, month, employeeIds)
        );
    }
}
