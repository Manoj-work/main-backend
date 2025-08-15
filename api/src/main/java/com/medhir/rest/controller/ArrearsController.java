package com.medhir.rest.controller;

import com.medhir.rest.dto.ArrearsRequestDTO;
import com.medhir.rest.dto.ArrearsResponseDTO;
import com.medhir.rest.service.ArrearsService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/arrears")
@CrossOrigin(origins = "*")
public class ArrearsController {

    @Autowired
    private ArrearsService arrearsService;

    @PostMapping
    public ResponseEntity<ArrearsResponseDTO> createOrUpdateArrears(@Valid @RequestBody ArrearsRequestDTO requestDTO) {
        try {
            ArrearsResponseDTO response = arrearsService.createOrUpdateArrears(requestDTO);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            throw e;
        }
    }

    @GetMapping("/company/{companyId}/month/{month}/year/{year}")
    public ResponseEntity<List<ArrearsResponseDTO>> getArrearsByCompanyAndMonth(
            @PathVariable String companyId,
            @PathVariable Integer month,
            @PathVariable Integer year) {
        try {
            List<ArrearsResponseDTO> response = arrearsService.getArrearsByCompanyAndMonth(companyId, month, year);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            throw e;
        }
    }

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<ArrearsResponseDTO>> getArrearsByEmployee(@PathVariable String employeeId) {
        try {
            List<ArrearsResponseDTO> response = arrearsService.getArrearsByEmployee(employeeId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            throw e;
        }
    }

    @GetMapping("/employee/{employeeId}/company/{companyId}/month/{month}/year/{year}")
    public ResponseEntity<ArrearsResponseDTO> getArrearsByEmployeeAndMonth(
            @PathVariable String employeeId,
            @PathVariable String companyId,
            @PathVariable Integer month,
            @PathVariable Integer year) {
        try {
            ArrearsResponseDTO response = arrearsService.getArrearsByEmployeeAndMonth(employeeId, companyId, month, year);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            throw e;
        }
    }
}
