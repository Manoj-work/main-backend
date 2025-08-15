package com.medhir.rest;

import com.medhir.rest.dto.ArrearsRequestDTO;
import com.medhir.rest.dto.ArrearsResponseDTO;
import com.medhir.rest.exception.BadRequestException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.Arrears;
import com.medhir.rest.repository.ArrearsRepository;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.repository.company.CompanyRepository;
import com.medhir.rest.service.ArrearsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@SpringBootTest
public class ArrearsApiTest {

    @MockBean
    private ArrearsRepository arrearsRepository;

    @MockBean
    private EmployeeRepository employeeRepository;

    @MockBean
    private CompanyRepository companyRepository;

    @Autowired
    private ArrearsService arrearsService;

    @Test
    public void testCreateArrears() {
        ArrearsRequestDTO requestDTO = ArrearsRequestDTO.builder()
                .employeeId("EMP001")
                .companyId("COMP001")
                .month(12)
                .year(2024)
                .arrearsPaid(5000.0f)
                .arrearsDeducted(1000.0f)
                .build();

        Arrears savedArrears = new Arrears();
        savedArrears.setId("ARR001");
        savedArrears.setEmployeeId("EMP001");
        savedArrears.setCompanyId("COMP001");
        savedArrears.setMonth(12);
        savedArrears.setYear(2024);
        savedArrears.setArrearsPaid(5000.0f);
        savedArrears.setArrearsDeducted(1000.0f);

        when(employeeRepository.findByEmployeeId("EMP001")).thenReturn(Optional.of(new com.medhir.rest.model.employee.EmployeeModel()));
        when(companyRepository.existsByCompanyId("COMP001")).thenReturn(true);
        when(arrearsRepository.findByEmployeeIdAndCompanyIdAndMonthAndYear(
                anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(Optional.empty());
        when(arrearsRepository.save(any(Arrears.class))).thenReturn(savedArrears);

        ArrearsResponseDTO response = arrearsService.createOrUpdateArrears(requestDTO);

        assertNotNull(response);
        assertEquals("EMP001", response.getEmployeeId());
        assertEquals("COMP001", response.getCompanyId());
        assertEquals(12, response.getMonth());
        assertEquals(2024, response.getYear());
        assertEquals(5000.0f, response.getArrearsPaid());
        assertEquals(1000.0f, response.getArrearsDeducted());
    }

    @Test
    public void testCreateArrearsWithInvalidCompany() {
        ArrearsRequestDTO requestDTO = ArrearsRequestDTO.builder()
                .employeeId("EMP001")
                .companyId("INVALID_COMP")
                .month(12)
                .year(2024)
                .arrearsPaid(5000.0f)
                .arrearsDeducted(1000.0f)
                .build();

        when(employeeRepository.findByEmployeeId("EMP001")).thenReturn(Optional.of(new com.medhir.rest.model.employee.EmployeeModel()));
        when(companyRepository.existsByCompanyId("INVALID_COMP")).thenReturn(false);

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            arrearsService.createOrUpdateArrears(requestDTO);
        });

        assertTrue(exception.getMessage().contains("Company not found with ID: INVALID_COMP"));
    }

    @Test
    public void testCreateArrearsWithInvalidEmployee() {
        ArrearsRequestDTO requestDTO = ArrearsRequestDTO.builder()
                .employeeId("INVALID_EMP")
                .companyId("COMP001")
                .month(12)
                .year(2024)
                .arrearsPaid(5000.0f)
                .arrearsDeducted(1000.0f)
                .build();

        when(employeeRepository.findByEmployeeId("INVALID_EMP")).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            arrearsService.createOrUpdateArrears(requestDTO);
        });

        assertTrue(exception.getMessage().contains("Employee not found with ID: INVALID_EMP"));
    }

    @Test
    public void testUpdateExistingArrears() {
        ArrearsRequestDTO requestDTO = ArrearsRequestDTO.builder()
                .employeeId("EMP001")
                .companyId("COMP001")
                .month(12)
                .year(2024)
                .arrearsPaid(6000.0f)
                .arrearsDeducted(1500.0f)
                .build();

        Arrears existingArrears = new Arrears();
        existingArrears.setId("ARR001");
        existingArrears.setEmployeeId("EMP001");
        existingArrears.setCompanyId("COMP001");
        existingArrears.setMonth(12);
        existingArrears.setYear(2024);
        existingArrears.setArrearsPaid(5000.0f);
        existingArrears.setArrearsDeducted(1000.0f);

        when(employeeRepository.findByEmployeeId("EMP001")).thenReturn(Optional.of(new com.medhir.rest.model.employee.EmployeeModel()));
        when(companyRepository.existsByCompanyId("COMP001")).thenReturn(true);
        when(arrearsRepository.findByEmployeeIdAndCompanyIdAndMonthAndYear(
                anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(Optional.of(existingArrears));
        when(arrearsRepository.save(any(Arrears.class))).thenReturn(existingArrears);

        ArrearsResponseDTO response = arrearsService.createOrUpdateArrears(requestDTO);

        assertNotNull(response);
        assertEquals(6000.0f, response.getArrearsPaid());
        assertEquals(1500.0f, response.getArrearsDeducted());
    }

    @Test
    public void testGetArrearsByCompanyAndMonth() {
        List<Arrears> arrearsList = Arrays.asList(
                createArrears("EMP001", "COMP001", 12, 2024, 5000.0f, 1000.0f),
                createArrears("EMP002", "COMP001", 12, 2024, 3000.0f, 500.0f)
        );

        when(companyRepository.existsByCompanyId("COMP001")).thenReturn(true);
        when(arrearsRepository.findByCompanyIdAndMonthAndYearOrderByEmployeeId(
                anyString(), anyInt(), anyInt()))
                .thenReturn(arrearsList);

        List<ArrearsResponseDTO> response = arrearsService.getArrearsByCompanyAndMonth("COMP001", 12, 2024);

        assertNotNull(response);
        assertEquals(2, response.size());
        assertEquals("EMP001", response.get(0).getEmployeeId());
        assertEquals("EMP002", response.get(1).getEmployeeId());
    }

    @Test
    public void testGetArrearsByCompanyAndMonthWithInvalidCompany() {
        when(companyRepository.existsByCompanyId("INVALID_COMP")).thenReturn(false);

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            arrearsService.getArrearsByCompanyAndMonth("INVALID_COMP", 12, 2024);
        });

        assertTrue(exception.getMessage().contains("Company not found with ID: INVALID_COMP"));
    }

    @Test
    public void testGetArrearsByEmployee() {
        List<Arrears> arrearsList = Arrays.asList(
                createArrears("EMP001", "COMP001", 12, 2024, 5000.0f, 1000.0f),
                createArrears("EMP001", "COMP001", 11, 2024, 3000.0f, 500.0f)
        );

        when(employeeRepository.findByEmployeeId("EMP001")).thenReturn(Optional.of(new com.medhir.rest.model.employee.EmployeeModel()));
        when(arrearsRepository.findByEmployeeIdOrderByYearDescMonthDesc(anyString()))
                .thenReturn(arrearsList);

        List<ArrearsResponseDTO> response = arrearsService.getArrearsByEmployee("EMP001");

        assertNotNull(response);
        assertEquals(2, response.size());
        assertEquals(12, response.get(0).getMonth());
        assertEquals(11, response.get(1).getMonth());
    }

    @Test
    public void testGetArrearsByEmployeeWithInvalidEmployee() {
        when(employeeRepository.findByEmployeeId("INVALID_EMP")).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            arrearsService.getArrearsByEmployee("INVALID_EMP");
        });

        assertTrue(exception.getMessage().contains("Employee not found with ID: INVALID_EMP"));
    }

    @Test
    public void testGetArrearsByEmployeeAndMonth() {
        Arrears arrears = createArrears("EMP001", "COMP001", 12, 2024, 5000.0f, 1000.0f);

        when(employeeRepository.findByEmployeeId("EMP001")).thenReturn(Optional.of(new com.medhir.rest.model.employee.EmployeeModel()));
        when(companyRepository.existsByCompanyId("COMP001")).thenReturn(true);
        when(arrearsRepository.findByEmployeeIdAndCompanyIdAndMonthAndYear(
                anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(Optional.of(arrears));

        ArrearsResponseDTO response = arrearsService.getArrearsByEmployeeAndMonth("EMP001", "COMP001", 12, 2024);

        assertNotNull(response);
        assertEquals("EMP001", response.getEmployeeId());
        assertEquals("COMP001", response.getCompanyId());
        assertEquals(12, response.getMonth());
        assertEquals(2024, response.getYear());
    }

    @Test
    public void testGetArrearsByEmployeeAndMonthWithInvalidCompany() {
        when(employeeRepository.findByEmployeeId("EMP001")).thenReturn(Optional.of(new com.medhir.rest.model.employee.EmployeeModel()));
        when(companyRepository.existsByCompanyId("INVALID_COMP")).thenReturn(false);

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            arrearsService.getArrearsByEmployeeAndMonth("EMP001", "INVALID_COMP", 12, 2024);
        });

        assertTrue(exception.getMessage().contains("Company not found with ID: INVALID_COMP"));
    }

    @Test
    public void testGetArrearsByEmployeeAndMonthWithInvalidEmployee() {
        when(employeeRepository.findByEmployeeId("INVALID_EMP")).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            arrearsService.getArrearsByEmployeeAndMonth("INVALID_EMP", "COMP001", 12, 2024);
        });

        assertTrue(exception.getMessage().contains("Employee not found with ID: INVALID_EMP"));
    }

    private Arrears createArrears(String employeeId, String companyId, int month, int year, 
                                 float arrearsPaid, float arrearsDeducted) {
        Arrears arrears = new Arrears();
        arrears.setId("ARR" + employeeId + month + year);
        arrears.setEmployeeId(employeeId);
        arrears.setCompanyId(companyId);
        arrears.setMonth(month);
        arrears.setYear(year);
        arrears.setArrearsPaid(arrearsPaid);
        arrears.setArrearsDeducted(arrearsDeducted);
        return arrears;
    }
}
