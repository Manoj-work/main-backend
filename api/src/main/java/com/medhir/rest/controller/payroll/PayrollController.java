package com.medhir.rest.controller.payroll;

import com.medhir.rest.dto.payroll.PayrollGenerationResponseDTO;
import com.medhir.rest.dto.payroll.PayrollRequestDTO;
import com.medhir.rest.dto.payroll.PayrollResponseDTO;
import com.medhir.rest.dto.payroll.PayslipResponseDTO;
import com.medhir.rest.dto.payroll.SendPayslipsRequestDTO;
import com.medhir.rest.dto.payroll.SendPayslipsResponseDTO;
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

    @PostMapping("/send-payslips")
    public ResponseEntity<SendPayslipsResponseDTO> setSendPayslipsFlag(@Valid @RequestBody SendPayslipsRequestDTO requestDTO) {
        SendPayslipsResponseDTO response = payrollService.setSendPayslipsFlag(requestDTO);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/employee/{employeeId}/payslip")
    public ResponseEntity<PayslipResponseDTO> getPayslipByEmployeeId(
        @PathVariable String employeeId,
        @RequestParam int year,
        @RequestParam int month) {
        
        PayslipResponseDTO response = payrollService.getPayslipByEmployeeId(employeeId, year, month);
        return ResponseEntity.ok(response);
    }
}
