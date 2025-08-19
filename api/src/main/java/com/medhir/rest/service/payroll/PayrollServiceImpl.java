package com.medhir.rest.service.payroll;

import com.medhir.rest.dto.payroll.*;
import com.medhir.rest.exception.PayrollGenerationException;
import com.medhir.rest.mapper.payroll.PayrollMapper;
import com.medhir.rest.model.attendance.DateWiseAttendance;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.model.leave.LeaveBalance;
import com.medhir.rest.model.payroll.PayrollModel;
import com.medhir.rest.model.settings.CompanyPayrollSettingsModel;
import com.medhir.rest.model.settings.DesignationModel;
import com.medhir.rest.model.settings.DepartmentModel;
import com.medhir.rest.repository.attendance.DateWiseAttendanceRepository;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.repository.leave.LeaveBalanceRepository;
import com.medhir.rest.repository.payroll.PayrollRepository;
import com.medhir.rest.repository.settings.CompanyPayrollSettingsRepository;
import com.medhir.rest.repository.settings.DesignationRepository;
import com.medhir.rest.service.leave.LeaveBalanceService;
import com.medhir.rest.repository.payroll.PayrollGenerationStatusRepository;
import com.medhir.rest.model.payroll.PayrollGenerationStatusModel;
import com.medhir.rest.service.settings.DepartmentService;
import com.medhir.rest.service.employee.EmployeeAdvanceService;
import com.medhir.rest.service.ArrearsService;
import com.medhir.rest.model.Arrears;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;
import java.util.ArrayList;
import java.util.Set;
import java.util.Map;
import com.medhir.rest.exception.IncompletePayrollException;

@Service
@RequiredArgsConstructor
@Slf4j
public class PayrollServiceImpl implements PayrollService {

    private final PayrollRepository payrollRepository;
    private final PayrollMapper payrollMapper;
    private final EmployeeRepository employeeRepository;
    private final DateWiseAttendanceRepository dateWiseAttendanceRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveBalanceService leaveBalanceService;
    private final CompanyPayrollSettingsRepository companyPayrollSettingsRepository;
    private final PayrollGenerationStatusRepository payrollGenerationStatusRepository;
    private final DesignationRepository designationRepository;
    private final DepartmentService departmentService;
    private final EmployeeAdvanceService employeeAdvanceService;
    private final ArrearsService arrearsService;

    @Override
    public PayrollGenerationResponseDTO generatePayroll(PayrollRequestDTO requestDTO) {
        log.info("Starting payroll generation for company: {}, year: {}, month: {}", 
                requestDTO.getCompanyId(), requestDTO.getYear(), requestDTO.getMonth());

        // Validate payroll generation dates
        validatePayrollGenerationDates(requestDTO.getCompanyId(), requestDTO.getYear(), requestDTO.getMonth());

        // Check if payroll generation is already in progress
        String statusId = PayrollGenerationStatusModel.generateId(
                requestDTO.getCompanyId(), requestDTO.getYear(), requestDTO.getMonth());
        
        PayrollGenerationStatusModel status = PayrollGenerationStatusModel.builder()
                .id(statusId)
                .companyId(requestDTO.getCompanyId())
                .year(requestDTO.getYear())
                .month(requestDTO.getMonth())
                .status("IN_PROGRESS")
                .startedAt(LocalDateTime.now())
                .build();
        
        payrollGenerationStatusRepository.save(status);

        // 1. Fetch all employees of that company who were active in that month
        List<EmployeeModel> employees = getActiveEmployeesForMonth(
                requestDTO.getCompanyId(), 
                requestDTO.getYear(), 
                requestDTO.getMonth()
        );

        log.info("Found {} active employees for payroll generation", employees.size());

        List<String> failedEmployeeIds = new ArrayList<>();
        List<String> failureReasons = new ArrayList<>();
        int successfulGenerations = 0;

        for (EmployeeModel employee : employees) {
            try {
                PayrollModel payrollModel = calculateEmployeePayroll(employee, requestDTO.getYear(), requestDTO.getMonth());
                if (payrollModel != null) {
                    payrollRepository.save(payrollModel);
                    
                    // Generate leave balances for current and next month
                    generateLeaveBalances(employee.getEmployeeId(), requestDTO.getYear(), requestDTO.getMonth());
                    
                    successfulGenerations++;
                    log.info("Generated payroll and leave balances for employee: {}", employee.getEmployeeId());
                } else {
                    failedEmployeeIds.add(employee.getEmployeeId());
                    failureReasons.add("No attendance records found for the month");
                    log.warn("Skipped payroll generation for employee: {} due to missing attendance records", employee.getEmployeeId());
                }
            } catch (Exception e) {
                failedEmployeeIds.add(employee.getEmployeeId());
                failureReasons.add("Error: " + e.getMessage());
                log.error("Error generating payroll for employee: {}", employee.getEmployeeId(), e);
            }
        }

        // Update status based on results
        status.setTotalEmployees(employees.size());
        status.setSuccessfulGenerations(successfulGenerations);
        status.setFailedGenerations(failedEmployeeIds.size());
        status.setCompletedAt(LocalDateTime.now());

        if (failedEmployeeIds.isEmpty()) {
            // All employees processed successfully
            status.setStatus("COMPLETED");
            log.info("Payroll generation completed successfully for all {} employees", employees.size());
        } else {
            // Some employees failed
            status.setStatus("FAILED");
            status.setErrorMessage(String.format("Failed to generate payroll for %d employees", failedEmployeeIds.size()));
            status.setFailedEmployeeIds(failedEmployeeIds);
            status.setFailureReasons(failureReasons);
            log.warn("Payroll generation failed for {} employees", failedEmployeeIds.size());
        }

        payrollGenerationStatusRepository.save(status);

        String message = String.format("Payroll generation completed. Success: %d, Failed: %d", 
                successfulGenerations, failedEmployeeIds.size());

        return PayrollGenerationResponseDTO.builder()
                .message(message)
                .totalEmployees(employees.size())
                .successfulGenerations(successfulGenerations)
                .failedGenerations(failedEmployeeIds.size())
                .failedEmployeeIds(failedEmployeeIds)
                .failureReasons(failureReasons)
                .build();
    }

    @Override
    public List<PayrollResponseDTO> getPayrolls(String companyId, int year, int month, String requesterEmployeeId, List<String> requesterRoles) {
        // Check if payroll generation is complete for this company, year, and month
        PayrollGenerationStatusModel status = payrollGenerationStatusRepository
                .findByCompanyIdAndYearAndMonth(companyId, year, month)
                .orElseThrow(() -> new IncompletePayrollException(
                    String.format("Payroll generation has not been initiated for company: %s, year: %d, month: %d", 
                        companyId, year, month)
                ));

        if (!"COMPLETED".equals(status.getStatus())) {
            if ("IN_PROGRESS".equals(status.getStatus())) {
                throw new IncompletePayrollException(
                    String.format("Payroll generation is still in progress for company: %s, year: %d, month: %d. " +
                        "Please wait until all employees are processed.", companyId, year, month)
                );
            } else if ("FAILED".equals(status.getStatus())) {
                // Use the stored failed employee information from the status
                List<String> failedEmployeeIds = status.getFailedEmployeeIds() != null ? 
                    status.getFailedEmployeeIds() : new ArrayList<>();
                List<String> failureReasons = status.getFailureReasons() != null ? 
                    status.getFailureReasons() : new ArrayList<>();
                
                throw new IncompletePayrollException(
                    String.format("Payroll generation failed for company: %s, year: %d, month: %d. " +
                        "Error: %s. Please regenerate payroll after fixing the issues.", 
                        companyId, year, month, status.getErrorMessage()),
                    failedEmployeeIds,
                    failureReasons
                );
            }
        }

        log.info("Payroll generation is complete. Fetching payroll data for company: {}, year: {}, month: {}", 
                companyId, year, month);

        // Get all payroll records for the company, year, and month
        List<PayrollModel> allPayrolls = payrollRepository.findByCompanyIdAndYearAndMonth(companyId, year, month);
        
        // Apply authorization filtering
        List<PayrollModel> filteredPayrolls = filterPayrollsByAuthorization(allPayrolls, requesterEmployeeId, requesterRoles, companyId);

        return filteredPayrolls.stream()
                .map(payrollMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public SendPayslipsResponseDTO setSendPayslipsFlag(SendPayslipsRequestDTO requestDTO) {
        log.info("Setting sendPayslips flag for {} employees", requestDTO.getEmployeeIds().size());
        
        List<String> failedEmployeeIds = new ArrayList<>();
        List<String> failureReasons = new ArrayList<>();
        int successfulUpdates = 0;
        
        for (String employeeId : requestDTO.getEmployeeIds()) {
            try {
                // Find all payroll records for this employee and set the flag to true
                List<PayrollModel> payrollRecords = payrollRepository.findByEmployeeId(employeeId);
                
                if (payrollRecords.isEmpty()) {
                    failedEmployeeIds.add(employeeId);
                    failureReasons.add("No payroll records found for employee");
                    log.warn("No payroll records found for employee: {}", employeeId);
                    continue;
                }
                
                // Update all payroll records for this employee
                for (PayrollModel payroll : payrollRecords) {
                    payroll.setSendPayslips(true);
                }
                
                payrollRepository.saveAll(payrollRecords);
                successfulUpdates++;
                log.info("Successfully set sendPayslips flag for employee: {}", employeeId);
                
            } catch (Exception e) {
                failedEmployeeIds.add(employeeId);
                failureReasons.add("Error: " + e.getMessage());
                log.error("Error setting sendPayslips flag for employee: {}", employeeId, e);
            }
        }
        
        String message = String.format("Send payslips flag updated. Success: %d, Failed: %d", 
                successfulUpdates, failedEmployeeIds.size());
        
        return SendPayslipsResponseDTO.builder()
                .message(message)
                .totalEmployees(requestDTO.getEmployeeIds().size())
                .successfulUpdates(successfulUpdates)
                .failedUpdates(failedEmployeeIds.size())
                .failedEmployeeIds(failedEmployeeIds)
                .failureReasons(failureReasons)
                .build();
    }

    @Override
    public PayslipResponseDTO getPayslipByEmployeeId(String employeeId, int year, int month) {
        log.info("Fetching payslip for employee: {} for year: {}, month: {}", employeeId, year, month);
        
        // Find payroll record for the specific employee, year, and month
        PayrollModel payroll = payrollRepository.findByEmployeeIdAndYearAndMonth(employeeId, year, month)
                .orElseThrow(() -> new IncompletePayrollException(
                    String.format("No payroll found for employee: %s, year: %d, month: %d", 
                        employeeId, year, month)
                ));
        
        // Check if sendPayslips flag is true
        if (!payroll.isSendPayslips()) {
            throw new IncompletePayrollException(
                String.format("Payslip not authorized for employee: %s, year: %d, month: %d. " +
                    "Send payslips flag must be set to true.", employeeId, year, month)
            );
        }
        
        log.info("Successfully fetched payslip for employee: {} with sendPayslips flag: {}", 
                employeeId, payroll.isSendPayslips());
        
        return payrollMapper.toPayslipDTO(payroll);
    }

    @Override
    public List<PayslipMonthYearDTO> getSentPayslipMonths(String employeeId) {
        log.info("Fetching sent payslip months for employee: {}", employeeId);
        
        // Find all payroll records for this employee where sendPayslips flag is true
        List<PayrollModel> sentPayslips = payrollRepository.findByEmployeeIdAndSendPayslipsTrue(employeeId);
        
        log.info("Found {} sent payslips for employee: {}", sentPayslips.size(), employeeId);
        
        // Convert to DTOs with month names
        return sentPayslips.stream()
                .map(payroll -> PayslipMonthYearDTO.builder()
                        .year(payroll.getYear())
                        .month(payroll.getMonth())
                        .monthName(getMonthName(payroll.getMonth()))
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * Validate if payroll generation is allowed based on company settings
     */
    private void validatePayrollGenerationDates(String companyId, int year, int month) {
        CompanyPayrollSettingsModel settings = companyPayrollSettingsRepository.findByCompanyId(companyId)
                .orElseGet(() -> {
                    log.warn("No payroll settings found for company: {}. Using default settings for validation.", companyId);
                    return getDefaultPayrollSettings(companyId);
                });

        // Check if payroll generation is enabled for this month
        if (!settings.isPayrollGenerationAllowed(year, month)) {
            LocalDate currentDate = LocalDate.now();
            LocalDate enablementDate = LocalDate.of(currentDate.getYear(), currentDate.getMonth(), settings.getPayrollEnablementDate());
            LocalDate previousMonth = currentDate.minusMonths(1);
            
            throw new PayrollGenerationException(
                String.format("Payroll generation is not allowed. Enablement date: %d of current month, Current date: %s, Target month: %d-%d, Previous month: %d-%d", 
                    settings.getPayrollEnablementDate(), currentDate, year, month, 
                    previousMonth.getYear(), previousMonth.getMonthValue())
            );
        }

        // Check if payroll generation is frozen
        if (settings.isPayrollGenerationFrozen(year, month)) {
            LocalDate currentDate = LocalDate.now();
            LocalDate enablementDate = LocalDate.of(currentDate.getYear(), currentDate.getMonth(), settings.getPayrollEnablementDate());
            LocalDate freezeDate = enablementDate.plusDays(settings.getFreezeAfterDays());
            
            throw new PayrollGenerationException(
                String.format("Payroll generation is frozen. Enablement date: %s, Freeze date: %s, Current date: %s", 
                    enablementDate, freezeDate, currentDate)
            );
        }

        log.info("Payroll generation validation passed for company: {}, year: {}, month: {}", companyId, year, month);
    }

    /**
     * Get active employees for the specified month based on joining date
     */
    private List<EmployeeModel> getActiveEmployeesForMonth(String companyId, int year, int month) {
        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate monthStart = yearMonth.atDay(1);
        LocalDate monthEnd = yearMonth.atEndOfMonth();

        return employeeRepository.findByCompanyId(companyId)
                .stream()
                .filter(employee -> {
                    LocalDate joiningDate = employee.getJoiningDate();
                    return joiningDate != null && joiningDate.isBefore(monthEnd.plusDays(1));
                })
                .collect(Collectors.toList());
    }

    /**
     * Calculate payroll for a specific employee
     */
    private PayrollModel calculateEmployeePayroll(EmployeeModel employee, int year, int month) {
        String employeeId = employee.getEmployeeId();
        int daysInMonth = YearMonth.of(year, month).lengthOfMonth();

        log.info("Calculating payroll for employee: {}, year: {}, month: {}, days in month: {}", 
                employeeId, year, month, daysInMonth);

        // Calculate paid days
        PaidDaysResult paidDaysResult = calculatePaidDays(employee, year, month, daysInMonth);
        
        // If no attendance records found, return null to indicate failure
        if (paidDaysResult == null) {
            log.error("Employee: {}, No attendance records found for month {}-{}, skipping payroll generation", 
                    employeeId, year, month);
            return null;
        }
        
        if (!paidDaysResult.isValid()) {
            log.error("Employee: {}, Invalid paid days calculation. Paid: {}, Absent: {}, Total: {}, Days in month: {}", 
                    employeeId, paidDaysResult.getPaidDays(), paidDaysResult.getAbsentDays(), 
                    paidDaysResult.getPaidDays() + paidDaysResult.getAbsentDays(), daysInMonth);
            return null;
        }

        // Get monthly CTC from employee salary details
        float monthlyCTC = 0.0f;
        if (employee.getSalaryDetails() != null) {
            monthlyCTC = employee.getSalaryDetails().getMonthlyCtc() != null ? 
                employee.getSalaryDetails().getMonthlyCtc().floatValue() : 0.0f;
        }

        // Get reimbursements from employee salary details
        float fuelReimbursements = 0.0f;
        float phoneReimbursements = 0.0f;
        if (employee.getSalaryDetails() != null) {
            fuelReimbursements = employee.getSalaryDetails().getFuelReimbursements() != null ? 
                employee.getSalaryDetails().getFuelReimbursements().floatValue() : 0.0f;
            phoneReimbursements = employee.getSalaryDetails().getPhoneReimbursements() != null ? 
                employee.getSalaryDetails().getPhoneReimbursements().floatValue() : 0.0f;
        }

        // Calculate salary components
        PayrollCalculationResult calculationResult = calculateSalaryComponents(monthlyCTC, paidDaysResult.getPaidDays(), daysInMonth, employee.getCompanyId(), employeeId, month, year, employee);

        // Calculate pro-rated reimbursements
        float fuelReimbursementThisMonth = (fuelReimbursements / daysInMonth) * paidDaysResult.getPaidDays();
        float phoneReimbursementThisMonth = (phoneReimbursements / daysInMonth) * paidDaysResult.getPaidDays();

        // Calculate total earnings (will be calculated after fetching arrears)

        // Fetch advance adjustment and salary advance balance from EmployeeAdvance
        float advanceAdjusted = 0.0f;
        float salaryAdvanceBalance = 0.0f;
        try {
            var advanceResponse = employeeAdvanceService.getAdvanceForEmployee(employeeId, month, year);
            if (advanceResponse != null) {
                advanceAdjusted = advanceResponse.getDeductedThisMonth();
                salaryAdvanceBalance = advanceResponse.getBalanceForNextMonth();
                log.info("Employee: {}, Advance adjustment fetched: {}, Salary advance balance: {}", 
                        employeeId, advanceAdjusted, salaryAdvanceBalance);
            }
        } catch (Exception e) {
            log.warn("Error fetching advance details for employee: {} in month {}-{}: {}", 
                    employeeId, year, month, e.getMessage());
            // Continue with 0 values if there's an error
        }

        // Fetch arrears for the current month
        float arrearsPaid = 0.0f;
        float arrearsDeducted = 0.0f;
        try {
            var arrearsResponse = arrearsService.getArrearsByEmployeeAndMonth(
                employeeId, 
                employee.getCompanyId(), 
                month, 
                year
            );
            
            if (arrearsResponse != null) {
                arrearsPaid = arrearsResponse.getArrearsPaid() != null ? arrearsResponse.getArrearsPaid() : 0.0f;
                arrearsDeducted = arrearsResponse.getArrearsDeducted() != null ? arrearsResponse.getArrearsDeducted() : 0.0f;
                
                log.info("Employee: {}, Arrears for month {}-{}: Paid: {}, Deducted: {}", 
                        employeeId, year, month, arrearsPaid, arrearsDeducted);
            }
        } catch (Exception e) {
            log.warn("Error fetching arrears for employee: {} in month {}-{}: {}", 
                    employeeId, year, month, e.getMessage());
            // Continue with 0 arrears if there's an error
        }

        // Calculate total earnings including arrears
        float totalEarningsPerMonth = monthlyCTC + fuelReimbursements + phoneReimbursements ;
        float totalEarningsThisMonth = calculationResult.getThisMonthSalary() + fuelReimbursementThisMonth + phoneReimbursementThisMonth + arrearsPaid;

        // Calculate net pay including reimbursements, advance adjustment, and arrears
        float netPay = (float) calculationResult.getNetPay() + fuelReimbursementThisMonth + phoneReimbursementThisMonth - advanceAdjusted + arrearsPaid - arrearsDeducted;

        // Keep paid days as float (no rounding)
        float paidDays = paidDaysResult.getPaidDays();
        int roundedMonthlyCTC = (int) Math.round(monthlyCTC);
        int roundedBasicPerMonth = (int) Math.round(calculationResult.getBasicPerMonth());
        int roundedHraPerMonth = (int) Math.round(calculationResult.getHraPerMonth());
        int roundedEmployerPFPerMonth = (int) Math.round(calculationResult.getEmployerPFPerMonth());
        int roundedEmployeePFPerMonth = (int) Math.round(calculationResult.getEmployeePFPerMonth());
        int roundedOtherAllowancesPerMonth = (int) Math.round(calculationResult.getOtherAllowancesPerMonth());
        int roundedBasicThisMonth = (int) Math.round(calculationResult.getBasicThisMonth());
        int roundedHraThisMonth = (int) Math.round(calculationResult.getHraThisMonth());
        int roundedEmployerPFThisMonth = (int) Math.round(calculationResult.getEmployerPFThisMonth());
        int roundedEmployeePFThisMonth = (int) Math.round(calculationResult.getEmployeePFThisMonth());
        int roundedOtherAllowancesThisMonth = (int) Math.round(calculationResult.getOtherAllowancesThisMonth());
        int roundedThisMonthSalary = (int) Math.round(calculationResult.getThisMonthSalary());
        int roundedPhoneReimbursementPerMonth = (int) Math.round(phoneReimbursements);
        int roundedFuelReimbursementPerMonth = (int) Math.round(fuelReimbursements);
        int roundedPhoneReimbursementThisMonth = (int) Math.round(phoneReimbursementThisMonth);
        int roundedFuelReimbursementThisMonth = (int) Math.round(fuelReimbursementThisMonth);
        int roundedProfessionalTax = (int) Math.round(calculationResult.getProfessionalTax());
        int roundedNetPay = (int) Math.round(netPay);

//        // Validate payroll calculation
//        boolean isValidCalculation = validatePayrollCalculation(
//            roundedMonthlyCTC, roundedBasicPerMonth, roundedHraPerMonth,
//            roundedEmployerPFPerMonth, roundedEmployeePFPerMonth, roundedOtherAllowancesPerMonth,
//            roundedThisMonthSalary, roundedPhoneReimbursementThisMonth, roundedFuelReimbursementThisMonth,
//            roundedProfessionalTax, roundedNetPay, Math.round(paidDays), daysInMonth, employee.isPfEnrolled(),
//            (int) Math.round(arrearsPaid), (int) Math.round(arrearsDeducted)
//        );

//        if (!isValidCalculation) {
//            log.error("Employee: {}, Payroll calculation validation failed", employeeId);
//            return null;
//        }

        log.info("Employee: {}, Payroll calculation completed successfully. Net Pay: {}", employeeId, roundedNetPay);

        // Fetch additional information for payslip
        String employeeName = employee.getName();
        LocalDate dateOfJoining = employee.getJoiningDate();
        String panNumber = "";
        if (employee.getIdProofs() != null && employee.getIdProofs().getPanNo() != null) {
            panNumber = employee.getIdProofs().getPanNo();
        }
        String uanNumber = employee.getUanNumber();
        
        // Get designation name
        String designationName = "";
        if (employee.getDesignation() != null && !employee.getDesignation().isEmpty()) {
            try {
                DesignationModel designation = designationRepository.findByDesignationId(employee.getDesignation()).orElse(null);
                if (designation != null) {
                    designationName = designation.getName();
                } else {
                    designationName = employee.getDesignation(); // Fallback to stored designation
                }
            } catch (Exception e) {
                log.warn("Error fetching designation for employee: {}, using stored designation: {}", 
                        employeeId, employee.getDesignation());
                designationName = employee.getDesignation();
            }
        }

        // Calculate loss of pay days
        float lossOfPayDays = daysInMonth - paidDays;

        // Fetch leave balance information
        float leavesTakenInThisMonth = 0.0f;
        float leavesEarnedInThisMonth = 0.0f;
        float compOffEarnedInThisMonth = 0.0f;
        float oldLeaveBalanceFromPreviousMonth = 0.0f;
        float newLeaveBalance = 0.0f;

        try {
            // Get current month leave balance
            String monthName = getMonthName(month);
            LeaveBalance currentMonthLeaveBalance = leaveBalanceRepository
                    .findByEmployeeIdAndMonthAndYear(employeeId, monthName, year)
                    .orElse(null);

            if (currentMonthLeaveBalance != null) {
                leavesTakenInThisMonth = currentMonthLeaveBalance.getLeavesTakenInThisMonth();
                leavesEarnedInThisMonth = currentMonthLeaveBalance.getLeavesEarnedInThisMonth();
                compOffEarnedInThisMonth = currentMonthLeaveBalance.getCompOffEarnedInThisMonth();
                newLeaveBalance = currentMonthLeaveBalance.getTotalAvailableBalance();
            }

            // Get previous month leave balance for old leave balance
            int prevMonth = month - 1;
            int prevYear = year;
            if (prevMonth < 1) {
                prevMonth = 12;
                prevYear = year - 1;
            }
            String prevMonthName = getMonthName(prevMonth);
            LeaveBalance previousMonthLeaveBalance = leaveBalanceRepository
                    .findByEmployeeIdAndMonthAndYear(employeeId, prevMonthName, prevYear)
                    .orElse(null);

            if (previousMonthLeaveBalance != null) {
                oldLeaveBalanceFromPreviousMonth = previousMonthLeaveBalance.getTotalAvailableBalance();
            }
        } catch (Exception e) {
            log.warn("Error fetching leave balance information for employee: {} in month {}-{}: {}", 
                    employeeId, year, month, e.getMessage());
        }

        return PayrollModel.builder()
                .id("payroll_" + employeeId + "_" + month + "_" + year)
                .companyId(employee.getCompanyId())
                .employeeId(employeeId)
                .year(year)
                .month(month)
                
                // Employee details for payslip
                .employeeName(employeeName)
                .dateOfJoining(dateOfJoining)
                .panNumber(panNumber)
                .uanNumber(uanNumber)
                .designationName(designationName)
                
                // Leave balance information
                .leavesTakenInThisMonth(leavesTakenInThisMonth)
                .leavesEarnedInThisMonth(leavesEarnedInThisMonth)
                .compOffEarnedInThisMonth(compOffEarnedInThisMonth)
                .oldLeaveBalanceFromPreviousMonth(oldLeaveBalanceFromPreviousMonth)
                .newLeaveBalance(newLeaveBalance)
                .lossOfPayDays(lossOfPayDays)
                .daysInMonth(daysInMonth)
                
                .paidDays(paidDays)
                .monthlyCTC(roundedMonthlyCTC)
                
                // Per month amounts
                .basicPerMonth(roundedBasicPerMonth)
                .hraPerMonth(roundedHraPerMonth)
                .employerPFPerMonth(roundedEmployerPFPerMonth)
                .employeePFPerMonth(roundedEmployeePFPerMonth)
                .otherAllowancesPerMonth(roundedOtherAllowancesPerMonth)
                
                // This month amounts (pro-rated)
                .basicThisMonth(roundedBasicThisMonth)
                .hraThisMonth(roundedHraThisMonth)
                .employerPFThisMonth(roundedEmployerPFThisMonth)
                .employeePFThisMonth(roundedEmployeePFThisMonth)
                .otherAllowancesThisMonth(roundedOtherAllowancesThisMonth)
                .thisMonthSalary(roundedThisMonthSalary)
                
                // Reimbursements (pro-rated)
                .phoneReimbursementPerMonth(roundedPhoneReimbursementPerMonth)
                .fuelReimbursementPerMonth(roundedFuelReimbursementPerMonth)
                .phoneReimbursementThisMonth(roundedPhoneReimbursementThisMonth)
                .fuelReimbursementThisMonth(roundedFuelReimbursementThisMonth)

                // Total earnings
                .totalEarningsPerMonth((int) Math.round(totalEarningsPerMonth))
                .totalEarningsThisMonth((int) Math.round(totalEarningsThisMonth))
                
                // Deductions
                .professionalTax(roundedProfessionalTax)
                .employerPFDeduction(roundedEmployerPFThisMonth)
                .employeePFDeduction(roundedEmployeePFThisMonth)
                .advanceAdjusted((int) Math.round(advanceAdjusted))
                .otherDeductions(0) // TODO: Fetch from other deduction records
                .salaryAdvanceBalance((int) Math.round(salaryAdvanceBalance))
                
                // Arrears fields
                .arrearsPaid((int) Math.round(arrearsPaid))
                .arrearsDeducted((int) Math.round(arrearsDeducted))
                
                // Total deductions calculation
                .totalDeductions(roundedEmployerPFThisMonth + roundedEmployeePFThisMonth + roundedProfessionalTax + 0 + (int) Math.round(advanceAdjusted) + (int) Math.round(arrearsDeducted)) // 0 for TDS (to be implemented later)
                
                .netPay(roundedNetPay)
                .sendPayslips(false) // Default to false for new payrolls
                .build();
    }

    /**
     * Validate payroll calculation to ensure all components add up correctly
     */
    private boolean validatePayrollCalculation(
            int monthlyCTC, int basicPerMonth, int hraPerMonth, 
            int employerPFPerMonth, int employeePFPerMonth, int otherAllowancesPerMonth,
            int thisMonthSalary, int phoneReimbursementThisMonth, int fuelReimbursementThisMonth,
            int professionalTax, int netPay, int paidDays, int daysInMonth, boolean isPfEnrolled,
            int arrearsPaid, int arrearsDeducted) {
        
        // Validate monthly components add up to monthly CTC
        int calculatedMonthlyCTC = basicPerMonth + hraPerMonth + otherAllowancesPerMonth;
        
        // Add PF components only if employee is PF enrolled
        if (isPfEnrolled) {
            calculatedMonthlyCTC += employerPFPerMonth + employeePFPerMonth;
        }
        
        boolean monthlyComponentsValid = Math.abs(calculatedMonthlyCTC - monthlyCTC) <= 1; // Allow 1 rupee difference due to rounding
        
        // Validate this month salary calculation
        int expectedThisMonthSalary = (monthlyCTC * paidDays) / daysInMonth;
        boolean thisMonthSalaryValid = Math.abs(expectedThisMonthSalary - thisMonthSalary) <= 1;
        
        // Calculate pro-rated basic for PF calculations (only if PF enrolled)
        int basicThisMonth = (basicPerMonth * paidDays) / daysInMonth;
        int employeePFThisMonth = 0;
        int employerPFThisMonth = 0;
        
        if (isPfEnrolled) {
            // Calculate PF using the same logic as calculateSalaryComponents (percentage-based with capping)
            employeePFThisMonth = (basicThisMonth * 12) / 100; // 12% of basic
            employerPFThisMonth = (basicThisMonth * 12) / 100; // 12% of basic
            
            // Apply PF capping (1800)
            if (employeePFThisMonth > 1800) {
                employeePFThisMonth = 1800;
            }
            if (employerPFThisMonth > 1800) {
                employerPFThisMonth = 1800;
            }
        }
        
        // Validate net pay calculation
        int expectedNetPay = thisMonthSalary - employeePFThisMonth - employerPFThisMonth - professionalTax + phoneReimbursementThisMonth + fuelReimbursementThisMonth + arrearsPaid - arrearsDeducted;
        boolean netPayValid = Math.abs(expectedNetPay - netPay) <= 1;
        
        // Log validation results
        log.info("Payroll validation - Monthly CTC: expected={}, calculated={}, valid={}, PF Enrolled={}", 
                monthlyCTC, calculatedMonthlyCTC, monthlyComponentsValid, isPfEnrolled);
        log.info("Payroll validation - This Month Salary: expected={}, calculated={}, valid={}", 
                expectedThisMonthSalary, thisMonthSalary, thisMonthSalaryValid);
        log.info("Payroll validation - Net Pay: expected={}, calculated={}, valid={}, Arrears Paid: {}, Arrears Deducted: {}", 
                expectedNetPay, netPay, netPayValid, arrearsPaid, arrearsDeducted);
        
        return monthlyComponentsValid && thisMonthSalaryValid && netPayValid;
    }

    /**
     * Calculate paid days from DateWiseAttendance, holidays, and approved leaves
     */
    private PaidDaysResult calculatePaidDays(EmployeeModel employee, int year, int month, int daysInMonth) {
        String employeeId = employee.getEmployeeId();
        LocalDate joiningDate = employee.getJoiningDate();
        
        log.info("Employee: {}, Joining Date: {}, Year: {}, Month: {}, Days in Month: {}", 
                employeeId, joiningDate, year, month, daysInMonth);
        
        float presentDays = 0.0f;
        float halfDays = 0.0f;
        float absentDays = 0.0f;
        float holidayDays = 0.0f;
        float naDays = 0.0f;
        
        // Calculate NA days before joining date
        if (joiningDate != null) {
            YearMonth yearMonth = YearMonth.of(year, month);
            LocalDate monthStart = yearMonth.atDay(1);
            LocalDate monthEnd = yearMonth.atEndOfMonth();
            
            // Count days from month start to joining date (exclusive)
            for (LocalDate date = monthStart; date.isBefore(joiningDate) && !date.isAfter(monthEnd); date = date.plusDays(1)) {
                naDays += 1.0f;
            }
            
            log.info("Employee: {}, NA Days calculated: {} (from {} to {})", 
                    employeeId, naDays, monthStart, joiningDate.minusDays(1));
        }
        
        // Get all DateWiseAttendance records for the month
        List<DateWiseAttendance> monthlyAttendance = dateWiseAttendanceRepository.findByYearAndMonth(year, month);
        
        // Check if employee has any attendance records for the month
        boolean hasAnyAttendanceRecord = false;
        
        // Process each day of the month
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate currentDate = LocalDate.of(year, month, day);
            
            // Skip if date is before joining date
            if (joiningDate != null && currentDate.isBefore(joiningDate)) {
                continue;
            }
            
            // Find attendance record for this day
            DateWiseAttendance.EmployeeAttendance employeeAttendance = null;
            for (DateWiseAttendance attendance : monthlyAttendance) {
                if (attendance.getDay() == day) {
                    if (attendance.getEmployeeAttendance() != null && 
                        attendance.getEmployeeAttendance().containsKey(employeeId)) {
                        employeeAttendance = attendance.getEmployeeAttendance().get(employeeId);
                        hasAnyAttendanceRecord = true;
                        break;
                    }
                }
            }
            
            if (employeeAttendance != null) {
                // Calculate working hours - check activities first, then fallback to workingHours
                float workingHours = 0.0f;
                if (employeeAttendance.getActivity() != null && !employeeAttendance.getActivity().isEmpty()) {
                    // Use the latest activity hours
                    DateWiseAttendance.Activity latestActivity = employeeAttendance.getActivity()
                        .getLast();
                    workingHours = latestActivity.getHours();
                } else {
                    // Fallback to main workingHours
                    workingHours = employeeAttendance.getWorkingHours();
                }
                
                float leaveUtilized = employeeAttendance.getLeaveUtilized();
                boolean isHoliday = employeeAttendance.isHoliday();
                
                // Determine attendance status based on new rules
                if (isHoliday) {
                    // Holiday = paid day
                    holidayDays += 1.0f;
                    log.debug("Employee: {}, Day: {}, Status: Holiday", employeeId, day);
                } else if (leaveUtilized == 1.0f) {
                    // Full day leave = paid day
                    presentDays += 1.0f;
                    log.debug("Employee: {}, Day: {}, Status: Present (Full Day Leave)", employeeId, day);
                } else if (leaveUtilized == 0.5f) {
                    if (workingHours >= 4.0f && workingHours < 8.0f) {
                        // Present with half day leave = paid day
                        presentDays += 1.0f;
                        log.debug("Employee: {}, Day: {}, Status: Present (Half Day Leave)", employeeId, day);
                    } else {
                        // Half day leave without sufficient hours = half day
                        halfDays += 0.5f;
                        log.debug("Employee: {}, Day: {}, Status: Half Day (Leave)", employeeId, day);
                    }
                } else if (workingHours >= 8.0f) {
                    // Present = paid day
                    presentDays += 1.0f;
                    log.debug("Employee: {}, Day: {}, Status: Present", employeeId, day);
                } else if (workingHours >= 4.0f && workingHours < 8.0f) {
                    // Half day = half paid day
                    halfDays += 0.5f;
                    log.debug("Employee: {}, Day: {}, Status: Half Day", employeeId, day);
                } else {
                    // Absent = unpaid day
                    absentDays += 1.0f;
                    log.debug("Employee: {}, Day: {}, Status: Absent", employeeId, day);
                }
            } else {
                // No attendance record found for this day
                log.debug("Employee: {}, Day: {}, Status: No Record", employeeId, day);
            }
        }
        
        // If employee has no attendance records at all, return null to indicate failure
        if (!hasAnyAttendanceRecord) {
            log.warn("Employee: {} has no attendance records for month {}-{}, skipping payroll generation", 
                    employeeId, year, month);
            return null;
        }
        
        float totalPaidDays = presentDays + halfDays + holidayDays;
        float totalAbsentDays = absentDays + naDays + halfDays; // P/A counts as both paid and absent
        
        // Validate calculation
        boolean isValid = Math.abs((totalPaidDays + totalAbsentDays) - daysInMonth) < 0.01;
        
        log.info("Employee: {}, Days calculation - Present: {}, Half: {}, Holiday: {}, Absent: {}, NA: {}, Total Paid: {}, Total Absent: {}, Days in Month: {}, Valid: {}", 
                employeeId, presentDays, halfDays, holidayDays, absentDays, naDays, totalPaidDays, totalAbsentDays, daysInMonth, isValid);
        
        return new PaidDaysResult(totalPaidDays, totalAbsentDays, isValid);
    }

    /**
     * Generate leave balances for current payroll month and next month
     */
    private void generateLeaveBalances(String employeeId, int year, int month) {
        try {
            log.info("Generating leave balances for employee: {} for month: {}-{} and next month", 
                    employeeId, year, month);

            // 1. Generate leave balance for current payroll month
            generateCurrentMonthLeaveBalance(employeeId, year, month);

            // 2. Generate leave balance for next month
            generateNextMonthLeaveBalance(employeeId, year, month);

            log.info("Successfully generated leave balances for employee: {}", employeeId);

        } catch (Exception e) {
            log.error("Error generating leave balances for employee: {} in month {}-{}: {}", 
                    employeeId, year, month, e.getMessage());
        }
    }

    /**
     * Generate leave balance for current payroll month
     */
    private void generateCurrentMonthLeaveBalance(String employeeId, int year, int month) {
        try {
            String monthName = getMonthName(month);
            
            // Calculate total leave utilized from attendance records
            float totalLeaveUtilized = (float) calculateTotalLeaveUtilized(employeeId, year, month);
            
            log.info("Employee: {}, Total leave utilized in {}-{}: {}", 
                    employeeId, year, month, totalLeaveUtilized);

            // Check if leave balance already exists
            LeaveBalance existingBalance = leaveBalanceRepository
                    .findByEmployeeIdAndMonthAndYear(employeeId, monthName, year)
                    .orElse(null);

            if (existingBalance != null) {
                // Update existing balance - replace leaves taken
                existingBalance.setLeavesTakenInThisMonth(totalLeaveUtilized);
                leaveBalanceRepository.save(existingBalance);
                log.info("Updated existing leave balance for employee: {} in {}-{}", 
                        employeeId, year, month);
            } else {
                // Create new leave balance
                LeaveBalance newBalance = new LeaveBalance();
                newBalance.setEmployeeId(employeeId);
                newBalance.setMonth(monthName);
                newBalance.setNumericMonth(month);
                newBalance.setYear(year);
                
                            // Calculate monthly leaves
            float earnedLeaves = leaveBalanceService.calculateMonthlyLeaves(employeeId);
                newBalance.setLeavesEarnedInThisMonth(earnedLeaves);
                newBalance.setCompOffEarnedInThisMonth(0.0f);
                newBalance.setLeavesTakenInThisMonth(totalLeaveUtilized);
                
                // Set carry forward from previous month
                setCarryForwardFromPreviousMonth(newBalance, employeeId, year, month);
                
                leaveBalanceRepository.save(newBalance);
                log.info("Created new leave balance for employee: {} in {}-{}", 
                        employeeId, year, month);
            }

        } catch (Exception e) {
            log.error("Error generating current month leave balance for employee: {} in {}-{}: {}", 
                    employeeId, year, month, e.getMessage());
        }
    }

    /**
     * Generate leave balance for next month
     */
    private void generateNextMonthLeaveBalance(String employeeId, int year, int month) {
        try {
            // Calculate next month and year
            int nextMonth = month + 1;
            int nextYear;
            if (nextMonth > 12) {
                nextMonth = 1;
                nextYear = year + 1;
            } else {
                nextYear = year;
            }

            String nextMonthName = getMonthName(nextMonth);
            
            log.info("Generating next month leave balance for employee: {} for {}-{}", 
                    employeeId, nextYear, nextMonth);

            // Delete existing balance if it exists and create new one
            leaveBalanceRepository.findByEmployeeIdAndMonthAndYear(employeeId, nextMonthName, nextYear)
                    .ifPresent(existingBalance -> {
                        leaveBalanceRepository.delete(existingBalance);
                        log.info("Deleted existing leave balance for employee: {} in {}-{}", 
                                employeeId, nextYear, nextMonthName);
                    });

            // Create new leave balance for next month
            LeaveBalance newBalance = new LeaveBalance();
            newBalance.setEmployeeId(employeeId);
            newBalance.setMonth(nextMonthName);
            newBalance.setNumericMonth(nextMonth);
            newBalance.setYear(nextYear);
            
            // Calculate monthly leaves
            float earnedLeaves = leaveBalanceService.calculateMonthlyLeaves(employeeId);
            newBalance.setLeavesEarnedInThisMonth(earnedLeaves);
                            newBalance.setCompOffEarnedInThisMonth(0.0f);
                            newBalance.setLeavesTakenInThisMonth(0.0f);
            
            // Set carry forward from current month (which acts as previous month for next month)
            setCarryForwardFromPreviousMonth(newBalance, employeeId, nextYear, nextMonth);
            
            leaveBalanceRepository.save(newBalance);
            log.info("Created new leave balance for employee: {} in {}-{}", 
                    employeeId, nextYear, nextMonth);

        } catch (Exception e) {
            log.error("Error generating next month leave balance for employee: {} from {}-{}: {}", 
                    employeeId, year, month, e.getMessage());
        }
    }

    /**
     * Calculate total leave utilized from attendance records for a month
     */
    private float calculateTotalLeaveUtilized(String employeeId, int year, int month) {
        try {
            List<DateWiseAttendance> monthlyAttendance = dateWiseAttendanceRepository.findByYearAndMonth(year, month);
            
            float totalLeaveUtilized = 0.0f;
            
            for (DateWiseAttendance attendance : monthlyAttendance) {
                if (attendance.getEmployeeAttendance() != null && 
                    attendance.getEmployeeAttendance().containsKey(employeeId)) {
                    
                    DateWiseAttendance.EmployeeAttendance employeeAttendance = 
                        attendance.getEmployeeAttendance().get(employeeId);
                    
                    totalLeaveUtilized += employeeAttendance.getLeaveUtilized();
                }
            }
            
            log.debug("Employee: {}, Month: {}-{}, Total leave utilized: {}", 
                    employeeId, year, month, totalLeaveUtilized);
            
            return totalLeaveUtilized;
            
        } catch (Exception e) {
            log.error("Error calculating total leave utilized for employee: {} in {}-{}: {}", 
                    employeeId, year, month, e.getMessage());
            return 0.0f;
        }
    }

    /**
     * Set carry forward amounts from previous month
     */
    private void setCarryForwardFromPreviousMonth(LeaveBalance newBalance, String employeeId, int year, int month) {
        try {
            // Calculate previous month and year
            int prevMonth = month - 1;
            int prevYear = year;
            if (prevMonth < 1) {
                prevMonth = 12;
                prevYear = year - 1;
            }
            
            String prevMonthName = getMonthName(prevMonth);
            
            // Get previous month balance
            LeaveBalance previousBalance = leaveBalanceRepository
                    .findByEmployeeIdAndMonthAndYear(employeeId, prevMonthName, prevYear)
                    .orElse(null);
            
            if (previousBalance == null) {
                // Case 1: No previous balance exists
                newBalance.setLeavesCarryForwardedFromPreviousMonth(0.0f);
                newBalance.setCompOffCarryForwardedFromPreviousMonth(0.0f);
                log.debug("Employee: {}, No previous balance found, setting carry forward to 0", employeeId);
            } else {
                // Case 2: Previous balance exists - Calculate carry forward
                float totalCompOff = previousBalance.getCompOffEarnedInThisMonth() + 
                                    previousBalance.getCompOffCarryForwardedFromPreviousMonth();
                float totalAnnual = previousBalance.getLeavesEarnedInThisMonth() + 
                                   previousBalance.getLeavesCarryForwardedFromPreviousMonth();
                float leavesTaken = previousBalance.getLeavesTakenInThisMonth();
                
                log.debug("Employee: {}, Previous balance - CompOff: {}, Annual: {}, Taken: {}", 
                        employeeId, totalCompOff, totalAnnual, leavesTaken);

                // First deduct from comp-off
                if (leavesTaken <= totalCompOff) {
                    // All leaves taken from comp-off
                    newBalance.setCompOffCarryForwardedFromPreviousMonth(totalCompOff - leavesTaken);
                    newBalance.setLeavesCarryForwardedFromPreviousMonth(totalAnnual);
                    log.debug("Employee: {}, Leaves deducted from comp-off. Carry forward - CompOff: {}, Annual: {}", 
                            employeeId, totalCompOff - leavesTaken, totalAnnual);
                } else {
                    // Comp-off fully used, remaining from annual
                    newBalance.setCompOffCarryForwardedFromPreviousMonth(0.0f);
                    newBalance.setLeavesCarryForwardedFromPreviousMonth(totalAnnual - (leavesTaken - totalCompOff));
                    log.debug("Employee: {}, Comp-off exhausted. Carry forward - CompOff: 0, Annual: {}", 
                            employeeId, totalAnnual - (leavesTaken - totalCompOff));
                }
            }
            
        } catch (Exception e) {
            log.error("Error setting carry forward for employee: {} in {}-{}: {}", 
                    employeeId, year, month, e.getMessage());
            // Set defaults in case of error
            newBalance.setLeavesCarryForwardedFromPreviousMonth(0.0f);
            newBalance.setCompOffCarryForwardedFromPreviousMonth(0.0f);
        }
    }

    /**
     * Convert numeric month to month name
     */
    private String getMonthName(int month) {
        switch (month) {
            case 1: return "JANUARY";
            case 2: return "FEBRUARY";
            case 3: return "MARCH";
            case 4: return "APRIL";
            case 5: return "MAY";
            case 6: return "JUNE";
            case 7: return "JULY";
            case 8: return "AUGUST";
            case 9: return "SEPTEMBER";
            case 10: return "OCTOBER";
            case 11: return "NOVEMBER";
            case 12: return "DECEMBER";
            default: throw new IllegalArgumentException("Invalid month: " + month);
        }
    }


    /**
     * Calculate salary components based on monthly CTC and paid days
     */
    private PayrollCalculationResult calculateSalaryComponents(float monthlyCTC, float paidDays, int daysInMonth, String companyId, String employeeId, int month, int year, EmployeeModel employee) {
        // Fetch company payroll settings
        CompanyPayrollSettingsModel companySettings = companyPayrollSettingsRepository.findByCompanyId(companyId)
                .orElseGet(() -> {
                    log.warn("No payroll settings found for company: {}. Using default values.", companyId);
                    return getDefaultPayrollSettings(companyId);
                });
        
        log.info("Using payroll settings for company: {} - Basic: {}%, HRA: {}%, PF: {}%, PF Cap: {}", 
                companyId, companySettings.getBasicPercentage(), companySettings.getHraPercentage(), 
                companySettings.getEmployeePfPercentage(), companySettings.getPfCap());
        
        // Calculate this month's salary based on paid days
        float thisMonthSalary = (monthlyCTC / daysInMonth) * paidDays;
        
        // Get pre-calculated salary components from employee model
        float basicPerMonth = 0.0f;
        float hraPerMonth = 0.0f;
        float otherAllowancesPerMonth = 0.0f;
        
        if (employee.getSalaryDetails() != null) {
            basicPerMonth = employee.getSalaryDetails().getBasicSalary() != null ? 
                employee.getSalaryDetails().getBasicSalary().floatValue() : 0.0f;
            hraPerMonth = employee.getSalaryDetails().getHra() != null ? 
                employee.getSalaryDetails().getHra().floatValue() : 0.0f;
            
            log.info("Employee: {} - Using pre-calculated values - Basic: {}, HRA: {}, PF Enrolled: {}", 
                    employeeId, basicPerMonth, hraPerMonth, employee.isPfEnrolled());
            
            // Calculate other allowances from employee model
            otherAllowancesPerMonth = employee.getSalaryDetails().getAllowances() != null ? 
                employee.getSalaryDetails().getAllowances().floatValue() : 0.0f;
                
            log.info("Employee: {} - Other Allowances: {}", employeeId, otherAllowancesPerMonth);
        } else {
            log.warn("Employee: {} has no salary details, using default values", employeeId);
        }
        
        // Calculate this month's components based on paid days
        float basicThisMonth = (basicPerMonth / daysInMonth) * paidDays;
        float hraThisMonth = (hraPerMonth / daysInMonth) * paidDays;
        float otherAllowancesThisMonth = (otherAllowancesPerMonth / daysInMonth) * paidDays;
        
        // Calculate PF from basic this month (pro-rated) and apply cap
        float employeePFPerMonth = 0.0f;
        float employerPFPerMonth = 0.0f;
        float employeePFThisMonth = 0.0f;
        float employerPFThisMonth = 0.0f;
        
        if (employee.isPfEnrolled()) {
            // Get PF percentages from company settings
            float employeePfPercentage = companySettings.getEmployeePfPercentage() != null ? 
                companySettings.getEmployeePfPercentage().floatValue() : 12.0f;
            float employerPfPercentage = companySettings.getEmployerPfPercentage() != null ? 
                companySettings.getEmployerPfPercentage().floatValue() : 12.0f;
            float pfCap = companySettings.getPfCap() != null ? 
                companySettings.getPfCap().floatValue() : 1800.0f;
            
            // Calculate PF from basic this month (pro-rated)
            employeePFThisMonth = (basicThisMonth * employeePfPercentage) / 100.0f;
            employerPFThisMonth = (basicThisMonth * employerPfPercentage) / 100.0f;
            
            // Apply PF capping
            if (employeePFThisMonth > pfCap) {
                employeePFThisMonth = pfCap;
            }
            if (employerPFThisMonth > pfCap) {
                employerPFThisMonth = pfCap;
            }
            
            // Calculate monthly PF values (for display purposes)
            employeePFPerMonth = (basicPerMonth * employeePfPercentage) / 100.0f;
            employerPFPerMonth = (basicPerMonth * employerPfPercentage) / 100.0f;
            
            // Apply PF capping to monthly values as well
            if (employeePFPerMonth > pfCap) {
                employeePFPerMonth = pfCap;
            }
            if (employerPFPerMonth > pfCap) {
                employerPFPerMonth = pfCap;
            }
            
            log.info("Employee: {} - PF calculations from basic this month - Employee PF: {} ({}), Employer PF: {} ({}), PF Cap: {}, PF Percentage: {}%", 
                    employeeId, employeePFPerMonth, employeePFThisMonth, employerPFPerMonth, employerPFThisMonth, pfCap, employeePfPercentage);
        } else {
            log.info("Employee: {} is not PF enrolled, skipping PF calculations", employeeId);
        }
        
        // Calculate professional tax using company settings
        float professionalTax = (float) calculateProfessionalTaxFromCompanySettings(monthlyCTC, companySettings);

        log.info("Employee: {} - Final calculated values - Basic: {} ({}), HRA: {} ({}), Employee PF: {} ({}), Employer PF: {} ({}), Other Allowances: {} ({}), Professional Tax: {}", 
                employeeId, 
                basicPerMonth, basicThisMonth, 
                hraPerMonth, hraThisMonth, 
                employeePFPerMonth, employeePFThisMonth, 
                employerPFPerMonth, employerPFThisMonth, 
                otherAllowancesPerMonth, otherAllowancesThisMonth, 
                professionalTax);

        // Calculate net pay
        float advanceAdjusted = 0.0f;
        float otherDeductions = 0.0f; // TODO: Fetch from other deduction records
        
        // Fetch advance adjustment from EmployeeAdvance
        try {
            var advanceResponse = employeeAdvanceService.getAdvanceForEmployee(employeeId, month, year);
            if (advanceResponse != null) {
                advanceAdjusted = advanceResponse.getDeductedThisMonth();
                log.debug("Employee: {}, Advance adjustment for salary components: {}", employeeId, advanceAdjusted);
            }
        } catch (Exception e) {
            log.debug("Error fetching advance adjustment for salary components for employee: {} in month {}-{}: {}", 
                    employeeId, year, month, e.getMessage());
            // Continue with 0 advance adjustment if there's an error
        }
        
        // Net pay = This month salary - Employee PF - Employer PF - Professional Tax - Advance - Other deductions
        float netPay = thisMonthSalary - employeePFThisMonth - employerPFThisMonth - professionalTax - advanceAdjusted - otherDeductions;
        
        return new PayrollCalculationResult(
                basicPerMonth, basicThisMonth,
                hraPerMonth, hraThisMonth,
                employeePFPerMonth, employeePFThisMonth,
                employerPFPerMonth, employerPFThisMonth,
                otherAllowancesPerMonth, otherAllowancesThisMonth,
                thisMonthSalary, netPay, professionalTax
        );
    }

    /**
     * Get default payroll settings when no company settings are found
     */
    private CompanyPayrollSettingsModel getDefaultPayrollSettings(String companyId) {
        CompanyPayrollSettingsModel defaultSettings = new CompanyPayrollSettingsModel();
        defaultSettings.setCompanyId(companyId);
        defaultSettings.setSettingsId("default_" + companyId);
        defaultSettings.setBasicPercentage(40.0);
        defaultSettings.setHraPercentage(40.0);
        defaultSettings.setEmployerPfPercentage(12.0);
        defaultSettings.setEmployeePfPercentage(12.0);
        defaultSettings.setPfCap(1800.0);
        defaultSettings.setProfessionalTaxThreshold(25000.0);
        defaultSettings.setProfessionalTaxAmountAboveThreshold(200.0);
        defaultSettings.setProfessionalTaxAmountBelowThreshold(0.0);
        // Set default payroll date restrictions
        defaultSettings.setPayrollEnablementDate(1); // 1st of month
        defaultSettings.setFreezeAfterDays(15); // 15 days after month end
        return defaultSettings;
    }

    /**
     * Calculate professional tax using company settings
     */
    private float calculateProfessionalTaxFromCompanySettings(float monthlyCTC, CompanyPayrollSettingsModel settings) {
        return settings.getProfessionalTaxAmount((double) monthlyCTC).floatValue();
    }

    /**
     * Helper class to hold paid days calculation results
     */
    private static class PaidDaysResult {
        private final float paidDays;
        private final float absentDays;
        private final boolean isValid;

        public PaidDaysResult(float paidDays, float absentDays, boolean isValid) {
            this.paidDays = paidDays;
            this.absentDays = absentDays;
            this.isValid = isValid;
        }

        public float getPaidDays() { return paidDays; }
        public float getAbsentDays() { return absentDays; }
        public boolean isValid() { return isValid; }
    }

    /**
     * Helper class to hold calculation results
     */
    private static class PayrollCalculationResult {
        private final float basicPerMonth;
        private final float basicThisMonth;
        private final float hraPerMonth;
        private final float hraThisMonth;
        private final float employeePFPerMonth;
        private final float employeePFThisMonth;
        private final float employerPFPerMonth;
        private final float employerPFThisMonth;
        private final float otherAllowancesPerMonth;
        private final float otherAllowancesThisMonth;
        private final float thisMonthSalary;
        private final float netPay;
        private final float professionalTax;

        public PayrollCalculationResult(float basicPerMonth, float basicThisMonth,
                                     float hraPerMonth, float hraThisMonth,
                                     float employeePFPerMonth, float employeePFThisMonth,
                                     float employerPFPerMonth, float employerPFThisMonth,
                                     float otherAllowancesPerMonth, float otherAllowancesThisMonth,
                                     float thisMonthSalary, float netPay, float professionalTax) {
            this.basicPerMonth = basicPerMonth;
            this.basicThisMonth = basicThisMonth;
            this.hraPerMonth = hraPerMonth;
            this.hraThisMonth = hraThisMonth;
            this.employeePFPerMonth = employeePFPerMonth;
            this.employeePFThisMonth = employeePFThisMonth;
            this.employerPFPerMonth = employerPFPerMonth;
            this.employerPFThisMonth = employerPFThisMonth;
            this.otherAllowancesPerMonth = otherAllowancesPerMonth;
            this.otherAllowancesThisMonth = otherAllowancesThisMonth;
            this.thisMonthSalary = thisMonthSalary;
            this.netPay = netPay;
            this.professionalTax = professionalTax;
        }

        public float getBasicPerMonth() { return basicPerMonth; }
        public float getBasicThisMonth() { return basicThisMonth; }
        public float getHraPerMonth() { return hraPerMonth; }
        public float getHraThisMonth() { return hraThisMonth; }
        public float getEmployeePFPerMonth() { return employeePFPerMonth; }
        public float getEmployeePFThisMonth() { return employeePFThisMonth; }
        public float getEmployerPFPerMonth() { return employerPFPerMonth; }
        public float getEmployerPFThisMonth() { return employerPFThisMonth; }
        public float getOtherAllowancesPerMonth() { return otherAllowancesPerMonth; }
        public float getOtherAllowancesThisMonth() { return otherAllowancesThisMonth; }
                 public float getThisMonthSalary() { return thisMonthSalary; }
         public float getNetPay() { return netPay; }
         public float getProfessionalTax() { return professionalTax; }
     }

    /**
     * Filter payrolls based on authorization rules similar to employee filtering
     */
    private List<PayrollModel> filterPayrollsByAuthorization(List<PayrollModel> allPayrolls, String requesterEmployeeId, List<String> requesterRoles, String companyId) {
        // If requester is company head, return all payrolls
        if (requesterRoles != null && requesterRoles.contains("COMPANY_HEAD")) {
            return allPayrolls;
        }

        // Fetch requester employee
        EmployeeModel requester = employeeRepository.findByEmployeeId(requesterEmployeeId).orElse(null);
        log.info("requester {}", requester);
        if (requester == null) {
            return new ArrayList<>();
        }

        // Get all departments with HR module
        List<DepartmentModel> allDepartments = departmentService.getDepartmentsByCompanyId(companyId);
        Set<String> hrDepartmentIds = allDepartments.stream()
                .filter(dept -> dept.getAssignedModules() != null)
                .filter(dept -> dept.getAssignedModules().stream()
                        .anyMatch(module -> "MOD_HR".equals(module.getModuleId())))
                .map(DepartmentModel::getDepartmentId)
                .collect(Collectors.toSet());
        
        log.info("HR department IDs: {}", hrDepartmentIds);
        
        // Get all employees in the company to check their departments and reporting relationships
        List<EmployeeModel> allEmployees = employeeRepository.findByCompanyId(companyId);
        Map<String, EmployeeModel> employeeMap = allEmployees.stream()
                .collect(Collectors.toMap(EmployeeModel::getEmployeeId, e -> e));
        
        // Filter payrolls based on authorization rules
        List<PayrollModel> filtered = allPayrolls.stream()
                .filter(payroll -> {
                    EmployeeModel employee = employeeMap.get(payroll.getEmployeeId());
                    if (employee == null) {
                        return false; // Skip if employee not found
                    }
                    
                    // Exclude COMPANY_HEAD role employees
                    if (employee.getRoles() != null && employee.getRoles().contains("COMPANY_HEAD")) {
                        return false;
                    }
                    
                    // If employee is in HR department, check if they report to requester
                    if (hrDepartmentIds.contains(employee.getDepartment())) {
                        return requesterEmployeeId.equals(employee.getReportingManager());
                    }
                    
                    // If not in HR department, include them
                    return true;
                })
                .collect(Collectors.toList());

        log.info("Filtered payrolls: {} out of {} total", filtered.size(), allPayrolls.size());
        return filtered;
    }
 }