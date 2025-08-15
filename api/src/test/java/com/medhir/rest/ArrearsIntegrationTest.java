package com.medhir.rest;

import com.medhir.rest.dto.ArrearsRequestDTO;
import com.medhir.rest.dto.ArrearsResponseDTO;
import com.medhir.rest.exception.BadRequestException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.Arrears;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.model.company.CompanyModel;
import com.medhir.rest.repository.ArrearsRepository;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.repository.company.CompanyRepository;
import com.medhir.rest.service.ArrearsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
public class ArrearsIntegrationTest {

    @Autowired
    private ArrearsService arrearsService;

    @Autowired
    private ArrearsRepository arrearsRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @BeforeEach
    public void setUp() {
        arrearsRepository.deleteAll();
        employeeRepository.deleteAll();
        companyRepository.deleteAll();
        
        // Create test company
        CompanyModel testCompany = new CompanyModel();
        testCompany.setCompanyId("TEST_COMP_001");
        testCompany.setName("Test Company");
        testCompany.setEmail("test@company.com");
        testCompany.setPhone("1234567890");
        testCompany.setRegAdd("Test Address");
        testCompany.setColorCode("#000000");
        companyRepository.save(testCompany);
        
        // Create test employees
        EmployeeModel testEmployee1 = new EmployeeModel();
        testEmployee1.setEmployeeId("TEST_EMP_001");
        testEmployee1.setCompanyId("TEST_COMP_001");
        testEmployee1.setFirstName("Test");
        testEmployee1.setLastName("Employee1");
        testEmployee1.setPhone("1234567890");
        testEmployee1.setEmailOfficial("emp1@test.com");
        employeeRepository.save(testEmployee1);
        
        EmployeeModel testEmployee2 = new EmployeeModel();
        testEmployee2.setEmployeeId("TEST_EMP_002");
        testEmployee2.setCompanyId("TEST_COMP_001");
        testEmployee2.setFirstName("Test");
        testEmployee2.setLastName("Employee2");
        testEmployee2.setPhone("0987654321");
        testEmployee2.setEmailOfficial("emp2@test.com");
        employeeRepository.save(testEmployee2);
    }

    @Test
    public void testArrearsLifecycle() {
        ArrearsRequestDTO createRequest = ArrearsRequestDTO.builder()
                .employeeId("TEST_EMP_001")
                .companyId("TEST_COMP_001")
                .month(12)
                .year(2024)
                .arrearsPaid(5000.0f)
                .arrearsDeducted(1000.0f)
                .build();

        ArrearsResponseDTO createdResponse = arrearsService.createOrUpdateArrears(createRequest);
        
        assertNotNull(createdResponse);
        assertEquals("TEST_EMP_001", createdResponse.getEmployeeId());
        assertEquals("TEST_COMP_001", createdResponse.getCompanyId());
        assertEquals(12, createdResponse.getMonth());
        assertEquals(2024, createdResponse.getYear());
        assertEquals(5000.0f, createdResponse.getArrearsPaid());
        assertEquals(1000.0f, createdResponse.getArrearsDeducted());

        ArrearsRequestDTO updateRequest = ArrearsRequestDTO.builder()
                .employeeId("TEST_EMP_001")
                .companyId("TEST_COMP_001")
                .month(12)
                .year(2024)
                .arrearsPaid(6000.0f)
                .arrearsDeducted(1500.0f)
                .build();

        ArrearsResponseDTO updatedResponse = arrearsService.createOrUpdateArrears(updateRequest);
        
        assertNotNull(updatedResponse);
        assertEquals(6000.0f, updatedResponse.getArrearsPaid());
        assertEquals(1500.0f, updatedResponse.getArrearsDeducted());

        List<ArrearsResponseDTO> companyMonthArrears = arrearsService.getArrearsByCompanyAndMonth("TEST_COMP_001", 12, 2024);
        
        assertNotNull(companyMonthArrears);
        assertEquals(1, companyMonthArrears.size());
        assertEquals("TEST_EMP_001", companyMonthArrears.get(0).getEmployeeId());

        List<ArrearsResponseDTO> employeeArrears = arrearsService.getArrearsByEmployee("TEST_EMP_001");
        
        assertNotNull(employeeArrears);
        assertEquals(1, employeeArrears.size());
        assertEquals("TEST_EMP_001", employeeArrears.get(0).getEmployeeId());
    }

    @Test
    public void testMultipleEmployeesArrears() {
        ArrearsRequestDTO emp1Request = ArrearsRequestDTO.builder()
                .employeeId("TEST_EMP_001")
                .companyId("TEST_COMP_001")
                .month(12)
                .year(2024)
                .arrearsPaid(5000.0f)
                .arrearsDeducted(1000.0f)
                .build();

        ArrearsRequestDTO emp2Request = ArrearsRequestDTO.builder()
                .employeeId("TEST_EMP_002")
                .companyId("TEST_COMP_001")
                .month(12)
                .year(2024)
                .arrearsPaid(3000.0f)
                .arrearsDeducted(500.0f)
                .build();

        arrearsService.createOrUpdateArrears(emp1Request);
        arrearsService.createOrUpdateArrears(emp2Request);

        List<ArrearsResponseDTO> companyMonthArrears = arrearsService.getArrearsByCompanyAndMonth("TEST_COMP_001", 12, 2024);
        
        assertNotNull(companyMonthArrears);
        assertEquals(2, companyMonthArrears.size());
        
        boolean emp1Found = companyMonthArrears.stream()
                .anyMatch(arrears -> "TEST_EMP_001".equals(arrears.getEmployeeId()));
        boolean emp2Found = companyMonthArrears.stream()
                .anyMatch(arrears -> "TEST_EMP_002".equals(arrears.getEmployeeId()));
        
        assertTrue(emp1Found, "Employee 1 arrears should be found");
        assertTrue(emp2Found, "Employee 2 arrears should be found");
    }

    @Test
    public void testGetArrearsByEmployeeAndMonth() {
        ArrearsRequestDTO request = ArrearsRequestDTO.builder()
                .employeeId("TEST_EMP_001")
                .companyId("TEST_COMP_001")
                .month(12)
                .year(2024)
                .arrearsPaid(5000.0f)
                .arrearsDeducted(1000.0f)
                .build();

        arrearsService.createOrUpdateArrears(request);

        ArrearsResponseDTO response = arrearsService.getArrearsByEmployeeAndMonth("TEST_EMP_001", "TEST_COMP_001", 12, 2024);
        
        assertNotNull(response);
        assertEquals("TEST_EMP_001", response.getEmployeeId());
        assertEquals("TEST_COMP_001", response.getCompanyId());
        assertEquals(12, response.getMonth());
        assertEquals(2024, response.getYear());
        assertEquals(5000.0f, response.getArrearsPaid());
        assertEquals(1000.0f, response.getArrearsDeducted());
    }

    @Test
    public void testValidationErrors() {
        ArrearsRequestDTO invalidMonthRequest = ArrearsRequestDTO.builder()
                .employeeId("TEST_EMP_001")
                .companyId("TEST_COMP_001")
                .month(13)
                .year(2024)
                .arrearsPaid(5000.0f)
                .arrearsDeducted(1000.0f)
                .build();

        assertThrows(BadRequestException.class, () -> {
            arrearsService.createOrUpdateArrears(invalidMonthRequest);
        });

        ArrearsRequestDTO negativeArrearsRequest = ArrearsRequestDTO.builder()
                .employeeId("TEST_EMP_001")
                .companyId("TEST_COMP_001")
                .month(12)
                .year(2024)
                .arrearsPaid(-1000.0f)
                .arrearsDeducted(1000.0f)
                .build();

        assertThrows(BadRequestException.class, () -> {
            arrearsService.createOrUpdateArrears(negativeArrearsRequest);
        });
    }

    @Test
    public void testCompanyValidation() {
        ArrearsRequestDTO request = ArrearsRequestDTO.builder()
                .employeeId("TEST_EMP_001")
                .companyId("INVALID_COMP")
                .month(12) // Changed from 13 to 12 to avoid month validation error
                .year(2024)
                .arrearsPaid(5000.0f)
                .arrearsDeducted(1000.0f)
                .build();

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> {
            arrearsService.createOrUpdateArrears(request);
        });

        assertTrue(exception.getMessage().contains("Company not found with ID: INVALID_COMP"));
    }
}
