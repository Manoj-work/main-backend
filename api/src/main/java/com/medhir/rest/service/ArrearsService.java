package com.medhir.rest.service;

import com.medhir.rest.dto.ArrearsRequestDTO;
import com.medhir.rest.dto.ArrearsResponseDTO;
import com.medhir.rest.exception.BadRequestException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.mapper.ArrearsMapper;
import com.medhir.rest.model.Arrears;
import com.medhir.rest.repository.ArrearsRepository;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.repository.company.CompanyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class ArrearsService {

    @Autowired
    private ArrearsRepository arrearsRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private ArrearsMapper arrearsMapper;

    public ArrearsResponseDTO createOrUpdateArrears(ArrearsRequestDTO requestDTO) {
        try {
            // Validate business rules
            if (requestDTO.getMonth() == null || requestDTO.getMonth() < 1 || requestDTO.getMonth() > 12) {
                throw new BadRequestException("Month must be between 1 and 12");
            }
            if (requestDTO.getYear() == null || requestDTO.getYear() < 1900) {
                throw new BadRequestException("Year must be valid");
            }
            if (requestDTO.getArrearsPaid() != null && requestDTO.getArrearsPaid() < 0) {
                throw new BadRequestException("Arrears paid cannot be negative");
            }
            if (requestDTO.getArrearsDeducted() != null && requestDTO.getArrearsDeducted() < 0) {
                throw new BadRequestException("Arrears deducted cannot be negative");
            }

            if (employeeRepository.findByEmployeeId(requestDTO.getEmployeeId()).isEmpty()) {
                throw new ResourceNotFoundException("Employee not found with ID: " + requestDTO.getEmployeeId());
            }

            if (!companyRepository.existsByCompanyId(requestDTO.getCompanyId())) {
                throw new ResourceNotFoundException("Company not found with ID: " + requestDTO.getCompanyId());
            }

            Optional<Arrears> existingArrears = arrearsRepository.findByEmployeeIdAndCompanyIdAndMonthAndYear(
                    requestDTO.getEmployeeId(), requestDTO.getCompanyId(), requestDTO.getMonth(), requestDTO.getYear()
            );

            Arrears arrears;
            if (existingArrears.isPresent()) {
                arrears = existingArrears.get();
                if (requestDTO.getArrearsPaid() != null) {
                    arrears.setArrearsPaid(requestDTO.getArrearsPaid());
                }
                if (requestDTO.getArrearsDeducted() != null) {
                    arrears.setArrearsDeducted(requestDTO.getArrearsDeducted());
                }
            } else {
                arrears = arrearsMapper.toModel(requestDTO);
            }

            arrears.setArrearsId(arrears.getArrearsId());

            Arrears savedArrears = arrearsRepository.save(arrears);
            return arrearsMapper.toResponseDTO(savedArrears);

        } catch (BadRequestException | ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error creating/updating arrears: " + e.getMessage());
        }
    }

    public List<ArrearsResponseDTO> getArrearsByCompanyAndMonth(String companyId, Integer month, Integer year) {
        try {
            if (!StringUtils.hasText(companyId)) {
                throw new BadRequestException("Company ID is required");
            }
            if (month == null || month < 1 || month > 12) {
                throw new BadRequestException("Month must be between 1 and 12");
            }
            if (year == null || year < 1900) {
                throw new BadRequestException("Year must be valid");
            }

            if (!companyRepository.existsByCompanyId(companyId)) {
                throw new ResourceNotFoundException("Company not found with ID: " + companyId);
            }

            List<Arrears> arrearsList = arrearsRepository.findByCompanyIdAndMonthAndYearOrderByEmployeeId(companyId, month, year);
            return arrearsMapper.toResponseDTOList(arrearsList);

        } catch (BadRequestException | ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error fetching arrears: " + e.getMessage());
        }
    }

    public List<ArrearsResponseDTO> getArrearsByEmployee(String employeeId) {
        try {
            if (!StringUtils.hasText(employeeId)) {
                throw new BadRequestException("Employee ID is required");
            }

            if (employeeRepository.findByEmployeeId(employeeId).isEmpty()) {
                throw new ResourceNotFoundException("Employee not found with ID: " + employeeId);
            }

            List<Arrears> arrearsList = arrearsRepository.findByEmployeeIdOrderByYearDescMonthDesc(employeeId);
            return arrearsMapper.toResponseDTOList(arrearsList);

        } catch (BadRequestException | ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error fetching employee arrears: " + e.getMessage());
        }
    }

    public ArrearsResponseDTO getArrearsByEmployeeAndMonth(String employeeId, String companyId, Integer month, Integer year) {
        try {
            if (!StringUtils.hasText(employeeId)) {
                throw new BadRequestException("Employee ID is required");
            }
            if (!StringUtils.hasText(companyId)) {
                throw new BadRequestException("Company ID is required");
            }
            if (month == null || month < 1 || month > 12) {
                throw new BadRequestException("Month must be between 1 and 12");
            }
            if (year == null || year < 1900) {
                throw new BadRequestException("Year must be valid");
            }

            if (employeeRepository.findByEmployeeId(employeeId).isEmpty()) {
                throw new ResourceNotFoundException("Employee not found with ID: " + employeeId);
            }

            if (!companyRepository.existsByCompanyId(companyId)) {
                throw new ResourceNotFoundException("Company not found with ID: " + companyId);
            }

            Optional<Arrears> arrears = arrearsRepository.findByEmployeeIdAndCompanyIdAndMonthAndYear(employeeId, companyId, month, year);
            
            if (arrears.isEmpty()) {
                throw new ResourceNotFoundException("Arrears not found for employee " + employeeId + " in " + month + "/" + year);
            }

            return arrearsMapper.toResponseDTO(arrears.get());

        } catch (BadRequestException | ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error fetching arrears: " + e.getMessage());
        }
    }
}
