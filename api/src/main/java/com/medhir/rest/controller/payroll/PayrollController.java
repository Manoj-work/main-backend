package com.medhir.rest.controller.payroll;

import com.medhir.rest.dto.payroll.PayrollGenerationResponseDTO;
import com.medhir.rest.dto.payroll.PayrollRequestDTO;
import com.medhir.rest.dto.payroll.PayrollResponseDTO;
import com.medhir.rest.dto.payroll.PayslipResponseDTO;
import com.medhir.rest.dto.payroll.SendPayslipsRequestDTO;
import com.medhir.rest.dto.payroll.SendPayslipsResponseDTO;
import com.medhir.rest.dto.payroll.PayslipMonthYearDTO;
import com.medhir.rest.service.payroll.PayrollService;
import com.medhir.rest.service.auth.JwtService;
import jakarta.servlet.http.HttpServletRequest;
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
    private final JwtService jwtService;

    @PostMapping("/generate")
    public ResponseEntity<PayrollGenerationResponseDTO> generatePayroll(@Valid @RequestBody PayrollRequestDTO requestDTO) {
        PayrollGenerationResponseDTO response = payrollService.generatePayroll(requestDTO);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/view")
    public ResponseEntity<List<PayrollResponseDTO>> getPayrolls(
        @RequestParam String companyId,
        @RequestParam int year,
        @RequestParam int month,
        HttpServletRequest request) {

        // Extract user information from JWT token
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        String employeeId = jwtService.extractEmployeeId(token);
        List<String> roles = jwtService.extractRoles(token);

        return ResponseEntity.ok(
            payrollService.getPayrolls(companyId, year, month, employeeId, roles)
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

    @GetMapping("/employee/{employeeId}/sent-payslips")
    public ResponseEntity<List<PayslipMonthYearDTO>> getSentPayslipMonths(@PathVariable String employeeId) {
        List<PayslipMonthYearDTO> response = payrollService.getSentPayslipMonths(employeeId);
        return ResponseEntity.ok(response);
    }
}
