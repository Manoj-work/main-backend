package com.medhir.rest.service.settings;

import com.medhir.rest.dto.settings.CompanyPayrollFreezeStatusRequestDTO;
import com.medhir.rest.dto.settings.CompanyPayrollFreezeStatusResponseDTO;
import com.medhir.rest.exception.BadRequestException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.mapper.settings.CompanyPayrollFreezeStatusMapper;
import com.medhir.rest.model.settings.CompanyPayrollFreezeStatus;
import com.medhir.rest.repository.settings.CompanyPayrollFreezeStatusRepository;
import com.medhir.rest.repository.company.CompanyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class CompanyPayrollFreezeStatusService {

    @Autowired
    private CompanyPayrollFreezeStatusRepository freezeStatusRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private CompanyPayrollFreezeStatusMapper freezeStatusMapper;

    /**
     * Check if payroll is frozen for a specific company, year, and month
     */
    public boolean isPayrollFrozen(String companyId, Integer year, Integer month) {
        try {
            validateCompanyExists(companyId);
            validateYearMonth(year, month);

            // OPTIMIZED: Use projection to get only the specific year/month status
            Optional<CompanyPayrollFreezeStatus> freezeStatus = freezeStatusRepository
                    .findByCompanyIdAndYearAndMonth(companyId, year, month);

            if (freezeStatus.isPresent()) {
                return freezeStatus.get().isPayrollFrozen(year, month);
            }
            return false; // Default to not frozen if no record exists
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, 
                "Error checking payroll freeze status: " + e.getMessage());
        }
    }

    /**
     * Create or update payroll freeze status for a company
     */
    public CompanyPayrollFreezeStatusResponseDTO setPayrollFreezeStatus(CompanyPayrollFreezeStatusRequestDTO requestDTO) {
        try {
            validateRequest(requestDTO);
            validateCompanyExists(requestDTO.getCompanyId());
            validateYearMonth(requestDTO.getYear(), requestDTO.getMonth());

            Optional<CompanyPayrollFreezeStatus> existingStatus = freezeStatusRepository
                    .findByCompanyId(requestDTO.getCompanyId());

            CompanyPayrollFreezeStatus freezeStatus;
            if (existingStatus.isPresent()) {
                freezeStatus = existingStatus.get();
                // Update the specific year/month's freeze status
                freezeStatus.setYearMonthFreezeStatus(requestDTO.getYear(), requestDTO.getMonth(), requestDTO.getIsFrozen());
            } else {
                freezeStatus = freezeStatusMapper.toModel(requestDTO);
                freezeStatus.setCreatedAt(LocalDateTime.now());
                // Initialize the freeze status map
                freezeStatus.setFreezeStatus(new java.util.HashMap<>());
                freezeStatus.setYearMonthFreezeStatus(requestDTO.getYear(), requestDTO.getMonth(), requestDTO.getIsFrozen());
            }

            freezeStatus.setUpdatedAt(LocalDateTime.now());
            CompanyPayrollFreezeStatus savedStatus = freezeStatusRepository.save(freezeStatus);
            return freezeStatusMapper.toResponseDTO(savedStatus);

        } catch (BadRequestException | ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, 
                "Error setting payroll freeze status: " + e.getMessage());
        }
    }

    // Private helper methods
    private void validateRequest(CompanyPayrollFreezeStatusRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new BadRequestException("Request cannot be null");
        }
        if (!StringUtils.hasText(requestDTO.getCompanyId())) {
            throw new BadRequestException("Company ID is required");
        }
        if (requestDTO.getYear() == null || requestDTO.getYear() < 1900) {
            throw new BadRequestException("Year must be valid");
        }
        if (requestDTO.getMonth() == null || requestDTO.getMonth() < 1 || requestDTO.getMonth() > 12) {
            throw new BadRequestException("Month must be between 1 and 12");
        }
        if (requestDTO.getIsFrozen() == null) {
            throw new BadRequestException("Freeze status is required");
        }
    }

    private void validateCompanyExists(String companyId) {
        if (!companyRepository.existsByCompanyId(companyId)) {
            throw new ResourceNotFoundException("Company not found with ID: " + companyId);
        }
    }

    private void validateYearMonth(Integer year, Integer month) {
        if (year == null || year < 1900) {
            throw new BadRequestException("Year must be valid");
        }
        if (month == null || month < 1 || month > 12) {
            throw new BadRequestException("Month must be between 1 and 12");
        }
    }
}
