package com.medhir.rest.service.employee;

import com.medhir.rest.dto.employee.EmployeeAdvanceRequestDTO;
import com.medhir.rest.dto.employee.EmployeeAdvanceResponseDTO;
import com.medhir.rest.exception.DuplicateResourceException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.mapper.employee.EmployeeAdvanceMapper;
import com.medhir.rest.model.employee.EmployeeAdvance;
import com.medhir.rest.repository.employee.EmployeeAdvanceRepository;
import com.medhir.rest.service.company.CompanyService;
import com.medhir.rest.service.employee.EmployeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmployeeAdvanceServiceImpl implements EmployeeAdvanceService {

    private final EmployeeAdvanceRepository employeeAdvanceRepository;
    private final EmployeeAdvanceMapper employeeAdvanceMapper;
    private final CompanyService companyService;
    private final EmployeeService employeeService;

    @Override
    public EmployeeAdvanceResponseDTO createAdvance(EmployeeAdvanceRequestDTO requestDTO) {
        try {
            log.info("Creating advance for employee {} for month {}-{}", 
                     requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear());

            // Validate company and employee existence
            validateCompanyAndEmployee(requestDTO.getCompanyId(), requestDTO.getEmployeeId());

            // Check if advance already exists
            if (advanceExists(requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear())) {
                throw new DuplicateResourceException("Advance already exists for employee " + requestDTO.getEmployeeId() + 
                                        " month " + requestDTO.getMonth() + "-" + requestDTO.getYear());
            }

            // Calculate old advance from previous month
            float oldAdvance = calculateOldAdvanceFromPreviousMonth(
                requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear());
            
            // Calculate balance for next month
            float balanceForNextMonth = oldAdvance + requestDTO.getThisMonthAdvance() - requestDTO.getDeductedThisMonth();
            
            // Create the advance with calculated values
            EmployeeAdvance employeeAdvance = EmployeeAdvance.builder()
                .id(EmployeeAdvance.generateId(requestDTO.getEmployeeId(), requestDTO.getYear(), requestDTO.getMonth()))
                .companyId(requestDTO.getCompanyId())
                .employeeId(requestDTO.getEmployeeId())
                .month(requestDTO.getMonth())
                .year(requestDTO.getYear())
                .oldAdvance(oldAdvance)
                .thisMonthAdvance(requestDTO.getThisMonthAdvance())
                .deductedThisMonth(requestDTO.getDeductedThisMonth())
                .balanceForNextMonth(balanceForNextMonth)
                .build();
            
            // Save to database
            EmployeeAdvance savedAdvance = employeeAdvanceRepository.save(employeeAdvance);
            
            log.info("Successfully created advance for employee {} month {}-{}. " +
                     "Old Advance: {}, This Month: {}, Deducted: {}, Balance: {}", 
                     requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear(),
                     oldAdvance, requestDTO.getThisMonthAdvance(), requestDTO.getDeductedThisMonth(), balanceForNextMonth);
            
            return employeeAdvanceMapper.toDTO(savedAdvance);
            
        } catch (DuplicateResourceException | ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error creating advance for employee {} month {}-{}: {}", 
                     requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear(), e.getMessage());
            throw new RuntimeException("Failed to create advance", e);
        }
    }

    @Override
    public EmployeeAdvanceResponseDTO updateAdvance(EmployeeAdvanceRequestDTO requestDTO) {
        try {
            log.info("Updating advance for employee {} for month {}-{}", 
                     requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear());

            // Validate company and employee existence
            validateCompanyAndEmployee(requestDTO.getCompanyId(), requestDTO.getEmployeeId());

            // Check if advance exists
            if (!advanceExists(requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear())) {
                throw new ResourceNotFoundException("Advance not found for employee " + requestDTO.getEmployeeId() + 
                                        " month " + requestDTO.getMonth() + "-" + requestDTO.getYear());
            }

            // Calculate old advance from previous month
            float oldAdvance = calculateOldAdvanceFromPreviousMonth(
                requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear());
            
            // Calculate balance for next month
            float balanceForNextMonth = oldAdvance + requestDTO.getThisMonthAdvance() - requestDTO.getDeductedThisMonth();
            
            // Create the updated advance
            EmployeeAdvance employeeAdvance = EmployeeAdvance.builder()
                .id(EmployeeAdvance.generateId(requestDTO.getEmployeeId(), requestDTO.getYear(), requestDTO.getMonth()))
                .companyId(requestDTO.getCompanyId())
                .employeeId(requestDTO.getEmployeeId())
                .month(requestDTO.getMonth())
                .year(requestDTO.getYear())
                .oldAdvance(oldAdvance)
                .thisMonthAdvance(requestDTO.getThisMonthAdvance())
                .deductedThisMonth(requestDTO.getDeductedThisMonth())
                .balanceForNextMonth(balanceForNextMonth)
                .build();
            
            // Save to database
            EmployeeAdvance savedAdvance = employeeAdvanceRepository.save(employeeAdvance);
            
            log.info("Successfully updated advance for employee {} month {}-{}. " +
                     "Old Advance: {}, This Month: {}, Deducted: {}, Balance: {}", 
                     requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear(),
                     oldAdvance, requestDTO.getThisMonthAdvance(), requestDTO.getDeductedThisMonth(), balanceForNextMonth);
            
            return employeeAdvanceMapper.toDTO(savedAdvance);
            
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error updating advance for employee {} month {}-{}: {}", 
                     requestDTO.getEmployeeId(), requestDTO.getMonth(), requestDTO.getYear(), e.getMessage());
            throw new RuntimeException("Failed to update advance", e);
        }
    }

    @Override
    public List<EmployeeAdvanceResponseDTO> getAllAdvancesForCompanyAndMonth(String companyId, int month, int year) {
        try {
            log.info("Fetching all advances for company {} month {}-{}", companyId, month, year);
            
            List<EmployeeAdvance> advances = employeeAdvanceRepository.findByCompanyIdAndMonthAndYear(companyId, month, year);
            
            log.info("Found {} advances for company {} month {}-{}", advances.size(), companyId, month, year);
            
            return employeeAdvanceMapper.toDTOList(advances);
            
        } catch (Exception e) {
            log.error("Error fetching advances for company {} month {}-{}: {}", companyId, month, year, e.getMessage());
            throw new RuntimeException("Failed to fetch advances for company and month", e);
        }
    }

    @Override
    public EmployeeAdvanceResponseDTO getAdvanceForEmployee(String employeeId, int month, int year) {
        try {
            log.info("Fetching advance for employee {} month {}-{}", employeeId, month, year);
            
            EmployeeAdvance advance = employeeAdvanceRepository
                .findByEmployeeIdAndMonthAndYear(employeeId, month, year)
                .orElseThrow(() -> new ResourceNotFoundException(
                    String.format("Advance not found for employee %s month %d-%d", employeeId, month, year)
                ));
            
            log.info("Successfully fetched advance for employee {} month {}-{}", employeeId, month, year);
            
            return employeeAdvanceMapper.toDTO(advance);
            
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error fetching advance for employee {} month {}-{}: {}", 
                     employeeId, month, year, e.getMessage());
            throw new RuntimeException("Failed to fetch advance for employee", e);
        }
    }



    @Override
    public boolean advanceExists(String employeeId, int month, int year) {
        try {
            return employeeAdvanceRepository.existsByEmployeeIdAndMonthAndYear(employeeId, month, year);
        } catch (Exception e) {
            log.error("Error checking if advance exists for employee {} month {}-{}: {}", 
                     employeeId, month, year, e.getMessage());
            return false;
        }
    }

    /**
     * Calculate old advance from the most recent previous advance
     */
    private float calculateOldAdvanceFromPreviousMonth(String employeeId, int month, int year) {
        try {
            log.debug("Looking for most recent previous advance for employee {} month {}-{}", 
                     employeeId, month, year);
            
            // Use the repository method to find advances before the target month/year
            List<EmployeeAdvance> previousAdvances = employeeAdvanceRepository.findAdvancesBeforeMonth(employeeId, month, year);
            
            if (previousAdvances.isEmpty()) {
                log.debug("No previous advances found for employee {} month {}-{}, using 0", 
                         employeeId, month, year);
                return 0.0f;
            }
            
            // Find the most recent advance from the list
            EmployeeAdvance mostRecentAdvance = null;
            
            for (EmployeeAdvance advance : previousAdvances) {
                // If we haven't found any advance yet, or this one is more recent
                if (mostRecentAdvance == null || 
                    advance.getYear() > mostRecentAdvance.getYear() ||
                    (advance.getYear() == mostRecentAdvance.getYear() && 
                     advance.getMonth() > mostRecentAdvance.getMonth())) {
                    mostRecentAdvance = advance;
                }
            }
            
            if (mostRecentAdvance != null) {
                float oldAdvance = mostRecentAdvance.getBalanceForNextMonth();
                log.debug("Found most recent previous advance for employee {} month {}-{}: {} (from month {}-{}), using balance: {}", 
                         employeeId, month, year, oldAdvance, 
                         mostRecentAdvance.getMonth(), mostRecentAdvance.getYear(), oldAdvance);
                return oldAdvance;
            } else {
                log.debug("No previous advances found for employee {} month {}-{}, using 0", 
                         employeeId, month, year);
                return 0.0f;
            }
            
        } catch (Exception e) {
            log.error("Error calculating old advance from previous month for employee {} month {}-{}: {}", 
                     employeeId, month, year, e.getMessage());
            return 0.0f; // Return 0 if there's an error
        }
    }

    /**
     * Validate that company and employee exist
     */
    private void validateCompanyAndEmployee(String companyId, String employeeId) {
        // Validate company exists
        try {
            var companyOpt = companyService.getCompanyById(companyId);
            if (companyOpt.isEmpty()) {
                throw new ResourceNotFoundException("Company not found with ID: " + companyId);
            }
        } catch (Exception e) {
            throw new ResourceNotFoundException("Company not found with ID: " + companyId);
        }

        // Validate employee exists
        try {
            var employeeOpt = employeeService.getEmployeeById(employeeId);
            if (employeeOpt.isEmpty()) {
                throw new ResourceNotFoundException("Employee not found with ID: " + employeeId);
            }
        } catch (Exception e) {
            throw new ResourceNotFoundException("Employee not found with ID: " + employeeId);
        }
    }

    
}
