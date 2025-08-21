package com.medhir.rest.controller.settings;

import com.medhir.rest.dto.settings.CompanyPayrollFreezeStatusRequestDTO;
import com.medhir.rest.dto.settings.CompanyPayrollFreezeStatusResponseDTO;
import com.medhir.rest.service.settings.CompanyPayrollFreezeStatusService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payroll-freeze-status")
public class CompanyPayrollFreezeStatusController {

    @Autowired
    private CompanyPayrollFreezeStatusService freezeStatusService;

    /**
     * Check if payroll is frozen for a specific company, year, and month
     */
    @GetMapping("/check/{companyId}/{year}/{month}")
    public ResponseEntity<Boolean> isPayrollFrozen(
            @PathVariable String companyId,
            @PathVariable Integer year,
            @PathVariable Integer month) {
        try {
            boolean isFrozen = freezeStatusService.isPayrollFrozen(companyId, year, month);
            return ResponseEntity.ok(isFrozen);
        } catch (Exception e) {
            throw e;
        }
    }

    /**
     * Create or update payroll freeze status
     */
    @PostMapping
    public ResponseEntity<Map<String, String>> setPayrollFreezeStatus(
            @Valid @RequestBody CompanyPayrollFreezeStatusRequestDTO requestDTO) {
        try {
            freezeStatusService.setPayrollFreezeStatus(requestDTO);
            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(Map.of("message", "Freeze status updated successfully"));
        } catch (Exception e) {
            throw e;
        }
    }

}
