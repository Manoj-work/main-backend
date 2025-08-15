package com.medhir.rest.service;

import com.medhir.rest.dto.ArrearsRequestDTO;
import com.medhir.rest.dto.ArrearsResponseDTO;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.mapper.ArrearsMapper;
import com.medhir.rest.model.Arrears;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.repository.ArrearsRepository;
import com.medhir.rest.repository.employee.EmployeeRepository;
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
    private ArrearsMapper arrearsMapper;

    public ArrearsResponseDTO createOrUpdateArrears(ArrearsRequestDTO requestDTO) {
        try {
            validateArrearsRequest(requestDTO);

            if (employeeRepository.findByEmployeeId(requestDTO.getEmployeeId()).isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee not found with ID: " + requestDTO.getEmployeeId());
            }

            Optional<Arrears> existingArrears = arrearsRepository.findByEmployeeIdAndCompanyIdAndMonthAndYear(
                    requestDTO.getEmployeeId(), requestDTO.getCompanyId(), requestDTO.getMonth(), requestDTO.getYear()
            );

            Arrears arrears;
            if (existingArrears.isPresent()) {
                arrears = existingArrears.get();
                arrears.setArrearsPaid(requestDTO.getArrearsPaid());
                arrears.setArrearsDeducted(requestDTO.getArrearsDeducted());
            } else {
                arrears = arrearsMapper.toModel(requestDTO);
            }

            arrears.setArrearsId(arrears.getArrearsId());

            Arrears savedArrears = arrearsRepository.save(arrears);
            return arrearsMapper.toResponseDTO(savedArrears);

        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error creating/updating arrears: " + e.getMessage());
        }
    }

    public List<ArrearsResponseDTO> getArrearsByCompanyAndMonth(String companyId, Integer month, Integer year) {
        try {
            if (!StringUtils.hasText(companyId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company ID is required");
            }
            if (month == null || month < 1 || month > 12) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Month must be between 1 and 12");
            }
            if (year == null || year < 1900) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Year must be valid");
            }

            List<Arrears> arrearsList = arrearsRepository.findByCompanyIdAndMonthAndYearOrderByEmployeeId(companyId, month, year);
            return arrearsMapper.toResponseDTOList(arrearsList);

        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error fetching arrears: " + e.getMessage());
        }
    }

    public List<ArrearsResponseDTO> getArrearsByEmployee(String employeeId) {
        try {
            if (!StringUtils.hasText(employeeId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee ID is required");
            }

            if (employeeRepository.findByEmployeeId(employeeId).isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found with ID: " + employeeId);
            }

            List<Arrears> arrearsList = arrearsRepository.findByEmployeeIdOrderByYearDescMonthDesc(employeeId);
            return arrearsMapper.toResponseDTOList(arrearsList);

        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error fetching employee arrears: " + e.getMessage());
        }
    }

    public ArrearsResponseDTO getArrearsByEmployeeAndMonth(String employeeId, String companyId, Integer month, Integer year) {
        try {
            if (!StringUtils.hasText(employeeId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee ID is required");
            }
            if (!StringUtils.hasText(companyId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company ID is required");
            }
            if (month == null || month < 1 || month > 12) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Month must be between 1 and 12");
            }
            if (year == null || year < 1900) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Year must be valid");
            }

            if (employeeRepository.findByEmployeeId(employeeId).isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found with ID: " + employeeId);
            }

            Optional<Arrears> arrears = arrearsRepository.findByEmployeeIdAndCompanyIdAndMonthAndYear(employeeId, companyId, month, year);
            
            if (arrears.isEmpty()) {
                throw new ResourceNotFoundException("Arrears not found for employee " + employeeId + " in " + month + "/" + year);
            }

            return arrearsMapper.toResponseDTO(arrears.get());

        } catch (ResponseStatusException | ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error fetching arrears: " + e.getMessage());
        }
    }

    private void validateArrearsRequest(ArrearsRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request cannot be null");
        }
        if (!StringUtils.hasText(requestDTO.getEmployeeId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Employee ID is required");
        }
        if (!StringUtils.hasText(requestDTO.getCompanyId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company ID is required");
        }
        if (requestDTO.getMonth() == null || requestDTO.getMonth() < 1 || requestDTO.getMonth() > 12) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Month must be between 1 and 12");
        }
        if (requestDTO.getYear() == null || requestDTO.getYear() < 1900) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Year must be valid");
        }
        if (requestDTO.getArrearsPaid() != null && requestDTO.getArrearsPaid() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Arrears paid cannot be negative");
        }
        if (requestDTO.getArrearsDeducted() != null && requestDTO.getArrearsDeducted() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Arrears deducted cannot be negative");
        }
    }
}
