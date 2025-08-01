package com.medhir.rest.controller.payroll;

import com.medhir.rest.dto.payroll.PayrollGenerationResponseDTO;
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
    public ResponseEntity<PayrollGenerationResponseDTO> generatePayroll(@Valid @RequestBody PayrollRequestDTO requestDTO) {
        PayrollGenerationResponseDTO response = payrollService.generatePayroll(requestDTO);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/view")
    public ResponseEntity<List<PayrollResponseDTO>> getPayrolls(
        @RequestParam String companyId,
        @RequestParam int year,
        @RequestParam int month) {

        return ResponseEntity.ok(
            payrollService.getPayrolls(companyId, year, month)
        );
    }
}
