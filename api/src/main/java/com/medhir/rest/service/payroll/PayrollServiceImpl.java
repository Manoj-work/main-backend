package com.medhir.rest.service.payroll;

import com.medhir.rest.dto.payroll.PayrollRequestDTO;
import com.medhir.rest.dto.payroll.PayrollResponseDTO;
import com.medhir.rest.dto.payroll.PayrollGenerationResponseDTO;
import com.medhir.rest.exception.PayrollGenerationException;
import com.medhir.rest.mapper.payroll.PayrollMapper;
import com.medhir.rest.model.attendance.AttendanceSummaryModel;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.model.leave.LeaveBalance;
import com.medhir.rest.model.payroll.PayrollModel;
import com.medhir.rest.model.settings.CompanyPayrollSettingsModel;
import com.medhir.rest.model.settings.DepartmentModel;
import com.medhir.rest.model.settings.ProfessionalTaxSettingsModel;
import com.medhir.rest.model.settings.PublicHolidayModel;
import com.medhir.rest.repository.attendance.AttendanceRepository;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.repository.leave.LeaveBalanceRepository;
import com.medhir.rest.repository.leave.LeaveRepository;
import com.medhir.rest.repository.payroll.PayrollRepository;
import com.medhir.rest.repository.settings.CompanyPayrollSettingsRepository;
import com.medhir.rest.repository.settings.DepartmentRepository;
import com.medhir.rest.repository.settings.ProfessionalTaxSettingsRepository;
import com.medhir.rest.repository.settings.PublicHolidayRepository;
import com.medhir.rest.repository.payroll.PayrollGenerationStatusRepository;
import com.medhir.rest.model.payroll.PayrollGenerationStatusModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.ArrayList;
import com.medhir.rest.exception.IncompletePayrollException;

@Service
@RequiredArgsConstructor
@Slf4j
public class PayrollServiceImpl implements PayrollService {

    private final PayrollRepository payrollRepository;
    private final PayrollMapper payrollMapper;
    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveRepository leaveRepository;
    private final DepartmentRepository departmentRepository;
    private final PublicHolidayRepository publicHolidayRepository;
    private final ProfessionalTaxSettingsRepository professionalTaxSettingsRepository;
    private final CompanyPayrollSettingsRepository companyPayrollSettingsRepository;
    private final PayrollGenerationStatusRepository payrollGenerationStatusRepository;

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
                    successfulGenerations++;
                    log.info("Generated payroll for employee: {}", employee.getEmployeeId());
                } else {
                    failedEmployeeIds.add(employee.getEmployeeId());
                    failureReasons.add("Invalid attendance calculation - paid days validation failed");
                    log.warn("Skipped payroll generation for employee: {} due to calculation validation failure", employee.getEmployeeId());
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
    public List<PayrollResponseDTO> getPayrolls(String companyId, int year, int month) {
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

        List<PayrollModel> models = payrollRepository.findByCompanyIdAndYearAndMonth(companyId, year, month);

        return models.stream()
                .map(payrollMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Validate if payroll generation is allowed based on company settings
     */
    private void validatePayrollGenerationDates(String companyId, int year, int month) {
        CompanyPayrollSettingsModel settings = companyPayrollSettingsRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new PayrollGenerationException("No payroll settings found for company: " + companyId));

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
        
        if (!paidDaysResult.isValid()) {
            log.error("Employee: {}, Invalid paid days calculation. Paid: {}, Absent: {}, Total: {}, Days in month: {}", 
                    employeeId, paidDaysResult.getPaidDays(), paidDaysResult.getAbsentDays(), 
                    paidDaysResult.getPaidDays() + paidDaysResult.getAbsentDays(), daysInMonth);
            return null;
        }

        // Get monthly CTC from employee salary details
        double monthlyCTC = 0.0;
        if (employee.getSalaryDetails() != null) {
            monthlyCTC = employee.getSalaryDetails().getMonthlyCtc() != null ? 
                employee.getSalaryDetails().getMonthlyCtc() : 0.0;
        }

        // Get reimbursements from employee salary details
        double fuelReimbursements = 0.0;
        double phoneReimbursements = 0.0;
        if (employee.getSalaryDetails() != null) {
            fuelReimbursements = employee.getSalaryDetails().getFuelReimbursements() != null ? 
                employee.getSalaryDetails().getFuelReimbursements() : 0.0;
            phoneReimbursements = employee.getSalaryDetails().getPhoneReimbursements() != null ? 
                employee.getSalaryDetails().getPhoneReimbursements() : 0.0;
        }

        // Calculate salary components
        PayrollCalculationResult calculationResult = calculateSalaryComponents(monthlyCTC, paidDaysResult.getPaidDays(), daysInMonth, employee.getCompanyId());

        // Calculate pro-rated reimbursements
        double fuelReimbursementThisMonth = (fuelReimbursements / daysInMonth) * paidDaysResult.getPaidDays();
        double phoneReimbursementThisMonth = (phoneReimbursements / daysInMonth) * paidDaysResult.getPaidDays();

        // Calculate net pay including reimbursements
        double netPay = calculationResult.getNetPay() + fuelReimbursementThisMonth + phoneReimbursementThisMonth;

        // Round off all values to integers
        int roundedPaidDays = (int) Math.round(paidDaysResult.getPaidDays());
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
        int roundedPhoneReimbursement = (int) Math.round(phoneReimbursementThisMonth);
        int roundedFuelReimbursement = (int) Math.round(fuelReimbursementThisMonth);
        int roundedProfessionalTax = (int) Math.round(calculationResult.getProfessionalTax());
        int roundedNetPay = (int) Math.round(netPay);

//        // Validate payroll calculation
//        boolean isValidCalculation = validatePayrollCalculation(
//            roundedMonthlyCTC, roundedBasicPerMonth, roundedHraPerMonth,
//            roundedEmployerPFPerMonth, roundedEmployeePFPerMonth, roundedOtherAllowancesPerMonth,
//            roundedThisMonthSalary, roundedPhoneReimbursement, roundedFuelReimbursement,
//            roundedProfessionalTax, roundedNetPay, roundedPaidDays, daysInMonth
//        );
//
//        if (!isValidCalculation) {
//            log.error("Employee: {}, Payroll calculation validation failed", employeeId);
//            return null;
//        }

        log.info("Employee: {}, Payroll calculation completed successfully. Net Pay: {}", employeeId, roundedNetPay);

        return PayrollModel.builder()
                .id("payroll_" + employeeId + "_" + month + "_" + year)
                .companyId(employee.getCompanyId())
                .employeeId(employeeId)
                .year(year)
                .month(month)
                .paidDays(roundedPaidDays)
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
                .phoneReimbursement(roundedPhoneReimbursement)
                .fuelReimbursement(roundedFuelReimbursement)
                .arrears(0) // TODO: Fetch from arrears records
                
                // Deductions
                .professionalTax(roundedProfessionalTax)
                .employerPFDeduction(roundedEmployerPFThisMonth)
                .employeePFDeduction(roundedEmployeePFThisMonth)
                .advanceAdjusted(0) // TODO: Fetch from advance records
                .otherDeductions(0) // TODO: Fetch from other deduction records
                
                .netPay(roundedNetPay)
                .build();
    }

    /**
     * Validate payroll calculation to ensure all components add up correctly
     */
    private boolean validatePayrollCalculation(
            int monthlyCTC, int basicPerMonth, int hraPerMonth, 
            int employerPFPerMonth, int employeePFPerMonth, int otherAllowancesPerMonth,
            int thisMonthSalary, int phoneReimbursement, int fuelReimbursement,
            int professionalTax, int netPay, int paidDays, int daysInMonth) {
        
        // Validate monthly components add up to monthly CTC
        int calculatedMonthlyCTC = basicPerMonth + hraPerMonth + employerPFPerMonth + employeePFPerMonth + otherAllowancesPerMonth;
        boolean monthlyComponentsValid = Math.abs(calculatedMonthlyCTC - monthlyCTC) <= 1; // Allow 1 rupee difference due to rounding
        
        // Validate this month salary calculation
        int expectedThisMonthSalary = (monthlyCTC * paidDays) / daysInMonth;
        boolean thisMonthSalaryValid = Math.abs(expectedThisMonthSalary - thisMonthSalary) <= 1;
        
        // Calculate pro-rated basic for PF calculations
        int basicThisMonth = (basicPerMonth * paidDays) / daysInMonth;
        
        // Calculate PF using the same logic as calculateSalaryComponents (percentage-based with capping)
        int employeePFThisMonth = (basicThisMonth * 12) / 100; // 12% of basic
        int employerPFThisMonth = (basicThisMonth * 12) / 100; // 12% of basic
        
        // Apply PF capping (1800)
        if (employeePFThisMonth > 1800) {
            employeePFThisMonth = 1800;
        }
        if (employerPFThisMonth > 1800) {
            employerPFThisMonth = 1800;
        }
        
        // Validate net pay calculation
        int expectedNetPay = thisMonthSalary - employeePFThisMonth - employerPFThisMonth - professionalTax + phoneReimbursement + fuelReimbursement;
        boolean netPayValid = Math.abs(expectedNetPay - netPay) <= 1;
        
        // Log validation results
        log.info("Payroll validation - Monthly CTC: expected={}, calculated={}, valid={}", 
                monthlyCTC, calculatedMonthlyCTC, monthlyComponentsValid);
        log.info("Payroll validation - This Month Salary: expected={}, calculated={}, valid={}", 
                expectedThisMonthSalary, thisMonthSalary, thisMonthSalaryValid);
        log.info("Payroll validation - Net Pay: expected={}, calculated={}, valid={}", 
                expectedNetPay, netPay, netPayValid);
        
        return monthlyComponentsValid && thisMonthSalaryValid && netPayValid;
    }

    /**
     * Calculate paid days from attendance, holidays, and approved leaves
     */
    private PaidDaysResult calculatePaidDays(EmployeeModel employee, int year, int month, int daysInMonth) {
        String employeeId = employee.getEmployeeId();
        LocalDate joiningDate = employee.getJoiningDate();
        
        log.info("Employee: {}, Joining Date: {}, Year: {}, Month: {}, Days in Month: {}", 
                employeeId, joiningDate, year, month, daysInMonth);
        
        double presentDays = 0.0;
        double halfDays = 0.0;
        double absentDays = 0.0;
        double holidayDays = 0.0;
        double naDays = 0.0;
        
        // Calculate NA days before joining date
        if (joiningDate != null) {
            YearMonth yearMonth = YearMonth.of(year, month);
            LocalDate monthStart = yearMonth.atDay(1);
            LocalDate monthEnd = yearMonth.atEndOfMonth();
            
            // Count days from month start to joining date (exclusive)
            for (LocalDate date = monthStart; date.isBefore(joiningDate) && !date.isAfter(monthEnd); date = date.plusDays(1)) {
                naDays += 1.0;
            }
            
            log.info("Employee: {}, NA Days calculated: {} (from {} to {})", 
                    employeeId, naDays, monthStart, joiningDate.minusDays(1));
        }
        
        // Get attendance summary for the employee
        AttendanceSummaryModel attendanceSummary = attendanceRepository.findByEmployeeId(employeeId)
                .orElse(null);
        
        if (attendanceSummary != null && attendanceSummary.getYears() != null) {
            String yearKey = String.valueOf(year);
            String monthKey = String.valueOf(month);
            
            AttendanceSummaryModel.YearAttendance yearAttendance = attendanceSummary.getYears().get(yearKey);
            if (yearAttendance != null && yearAttendance.getMonths() != null) {
                AttendanceSummaryModel.MonthAttendance monthAttendance = yearAttendance.getMonths().get(monthKey);
                if (monthAttendance != null && monthAttendance.getDays() != null) {
                    // Count days from attendance
                    for (Map.Entry<String, AttendanceSummaryModel.DayAttendanceMeta> entry : monthAttendance.getDays().entrySet()) {
                        String dayKey = entry.getKey();
                        AttendanceSummaryModel.DayAttendanceMeta dayMeta = entry.getValue();
                        String statusCode = dayMeta.getStatusCode();
                        LocalDate attendanceDate = LocalDate.of(year, month, Integer.parseInt(dayKey));

                        // Check if date is before joining date
                        if (joiningDate != null && attendanceDate.isBefore(joiningDate)) {
                            // This should not happen as we already calculated NA days above
                            // But if there's attendance data before joining date, we'll count it as NA
                            // Don't add to naDays again as it's already calculated above
                        } else {
                            switch (statusCode) {
                                case "P":
                                    presentDays += 1.0;
                                    break;
                                case "P/A":
                                    halfDays += 0.5;
                                    break;
                                case "A":
                                    absentDays += 1.0;
                                    break;
                                case "H":
                                    // Don't count H from attendance, we'll calculate holidays separately
                                    break;
                                default:
                                    // Unknown status, count as absent
                                    absentDays += 1.0;
                                    break;
                            }
                        }
                    }
                }
            }
        }
        
        // Calculate holidays from department weekly holidays and public holidays
        holidayDays = calculateHolidays(employee, year, month, joiningDate);
        
        // Add approved leaves for the month from LeaveBalance
        double approvedLeaveDays = getApprovedLeaveDaysFromBalance(employeeId, year, month);
        
        double totalPaidDays = presentDays + halfDays + holidayDays + approvedLeaveDays;
        double totalAbsentDays = absentDays + naDays + halfDays; // P/A counts as both paid and absent
        
        // Validate calculation
        boolean isValid = Math.abs((totalPaidDays + totalAbsentDays) - daysInMonth) < 0.01;
        
        log.info("Employee: {}, Days calculation - Present: {}, Half: {}, Holiday: {}, Leaves: {}, Absent: {}, NA: {}, Total Paid: {}, Total Absent: {}, Days in Month: {}, Valid: {}", 
                employeeId, presentDays, halfDays, holidayDays, approvedLeaveDays, absentDays, naDays, totalPaidDays, totalAbsentDays, daysInMonth, isValid);
        
        return new PaidDaysResult(totalPaidDays, totalAbsentDays, isValid);
    }

    /**
     * Calculate holidays from department weekly holidays and public holidays
     */
    private double calculateHolidays(EmployeeModel employee, int year, int month, LocalDate joiningDate) {
        double holidayDays = 0.0;
        YearMonth yearMonth = YearMonth.of(year, month);
        LocalDate monthStart = yearMonth.atDay(1);
        LocalDate monthEnd = yearMonth.atEndOfMonth();
        
        // Get department weekly holidays using departmentId
        DepartmentModel department = departmentRepository.findByDepartmentId(employee.getDepartment())
                .orElse(null);
        
        List<String> weeklyHolidays = department != null ? department.getWeeklyHolidays() : List.of();
        
        // Get public holidays for the company
        List<PublicHolidayModel> publicHolidays = publicHolidayRepository.findByCompanyId(employee.getCompanyId());
        
        log.info("Employee: {}, Joining Date: {}, Month Start: {}, Month End: {}", 
                employee.getEmployeeId(), joiningDate, monthStart, monthEnd);
        
        // Calculate holidays for each day of the month
        for (LocalDate date = monthStart; !date.isAfter(monthEnd); date = date.plusDays(1)) {
            // Skip if date is before joining date
            if (joiningDate != null && date.isBefore(joiningDate)) {
                continue;
            }
            
            // Check if it's a weekly holiday - convert to proper case
            DayOfWeek dayOfWeek = date.getDayOfWeek();
            String dayName = dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);
            boolean isWeeklyHoliday = weeklyHolidays.contains(dayName);
            
            // Check if it's a public holiday
            final LocalDate currentDate = date;
            boolean isPublicHoliday = publicHolidays.stream()
                    .anyMatch(holiday -> holiday.getDate().equals(currentDate));
            
            if (isWeeklyHoliday || isPublicHoliday) {
                holidayDays += 1.0;
            }
        }
        
        log.info("Employee: {}, Department: {}, Weekly Holidays: {}, Total Holiday Days: {}", 
                employee.getEmployeeId(), employee.getDepartment(), weeklyHolidays, holidayDays);
        
        return holidayDays;
    }

    /**
     * Get approved leave days for the specified month from LeaveBalance
     */
    private double getApprovedLeaveDaysFromBalance(String employeeId, int year, int month) {
        // Convert numeric month to string month name for LeaveBalance lookup
        String monthName = getMonthName(month);
        
        // Find leave balance for the specific month and year
        LeaveBalance leaveBalance = leaveBalanceRepository.findByEmployeeIdAndMonthAndYear(employeeId, monthName, year)
                .orElse(null);
        
        if (leaveBalance != null) {
            double leavesTaken = leaveBalance.getLeavesTakenInThisMonth();
            log.info("Employee: {}, Leaves taken in {} {}: {}", employeeId, monthName, year, leavesTaken);
            return leavesTaken;
        }
        
        log.info("Employee: {}, No leave balance found for {} {}", employeeId, monthName, year);
        return 0.0;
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
    private PayrollCalculationResult calculateSalaryComponents(double monthlyCTC, double paidDays, int daysInMonth, String companyId) {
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
        double thisMonthSalary = (monthlyCTC / daysInMonth) * paidDays;
        
        // Calculate basic salary using company settings
        double basicPerMonth = monthlyCTC * (companySettings.getBasicPercentage() / 100.0);
        // Round basic salary to nearest 1000
        basicPerMonth = Math.round(basicPerMonth / 1000.0) * 1000.0;
        double basicThisMonth = (basicPerMonth / daysInMonth) * paidDays;
        
        // Calculate HRA using company settings
        double hraPerMonth = basicPerMonth * (companySettings.getHraPercentage() / 100.0);
        double hraThisMonth = basicThisMonth * (companySettings.getHraPercentage() / 100.0);
        
        // Calculate PF contributions using company settings
        double employeePFPerMonth = basicPerMonth * (companySettings.getEmployeePfPercentage() / 100.0);
        double employerPFPerMonth = basicPerMonth * (companySettings.getEmployerPfPercentage() / 100.0);
        
        // Apply PF capping from company settings
        double pfCap = companySettings.getPfCap();
        if (employeePFPerMonth > pfCap) {
            employeePFPerMonth = pfCap;
        }
        if (employerPFPerMonth > pfCap) {
            employerPFPerMonth = pfCap;
        }
        
        double employeePFThisMonth = basicThisMonth * (companySettings.getEmployeePfPercentage() / 100.0);
        double employerPFThisMonth = basicThisMonth * (companySettings.getEmployerPfPercentage() / 100.0);

        // Apply PF capping from company settings
        if (employeePFThisMonth > pfCap) {
            employeePFThisMonth = pfCap;
        }
        if (employerPFThisMonth > pfCap) {
            employerPFThisMonth = pfCap;
        }
        
        // Calculate other allowances
        double otherAllowancesPerMonth = monthlyCTC - (basicPerMonth + hraPerMonth + employeePFPerMonth + employerPFPerMonth);
        double otherAllowancesThisMonth = thisMonthSalary -(basicThisMonth + hraThisMonth+ employeePFThisMonth + employerPFThisMonth);
        
        // Calculate professional tax using company settings
        double professionalTax = calculateProfessionalTaxFromCompanySettings(monthlyCTC, companySettings);
        
        // Calculate net pay
        double advanceAdjusted = 0.0; // TODO: Fetch from advance records
        double otherDeductions = 0.0; // TODO: Fetch from other deduction records
        
        // Net pay = This month salary - Employee PF - Employer PF - Professional Tax - Advance - Other deductions
        double netPay = thisMonthSalary - employeePFThisMonth -employerPFThisMonth- professionalTax - advanceAdjusted - otherDeductions;
        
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
        defaultSettings.setBasicPercentage(40.0);
        defaultSettings.setHraPercentage(40.0);
        defaultSettings.setEmployerPfPercentage(12.0);
        defaultSettings.setEmployeePfPercentage(12.0);
        defaultSettings.setPfCap(1800.0);
        defaultSettings.setProfessionalTaxThreshold(25000.0);
        defaultSettings.setProfessionalTaxAmountAboveThreshold(200.0);
        defaultSettings.setProfessionalTaxAmountBelowThreshold(0.0);
        return defaultSettings;
    }

    /**
     * Calculate professional tax using company settings
     */
    private double calculateProfessionalTaxFromCompanySettings(double monthlyCTC, CompanyPayrollSettingsModel settings) {
        return settings.getProfessionalTaxAmount(monthlyCTC);
    }

    /**
     * Helper class to hold paid days calculation results
     */
    private static class PaidDaysResult {
        private final double paidDays;
        private final double absentDays;
        private final boolean isValid;

        public PaidDaysResult(double paidDays, double absentDays, boolean isValid) {
            this.paidDays = paidDays;
            this.absentDays = absentDays;
            this.isValid = isValid;
        }

        public double getPaidDays() { return paidDays; }
        public double getAbsentDays() { return absentDays; }
        public boolean isValid() { return isValid; }
    }

    /**
     * Helper class to hold calculation results
     */
    private static class PayrollCalculationResult {
        private final double basicPerMonth;
        private final double basicThisMonth;
        private final double hraPerMonth;
        private final double hraThisMonth;
        private final double employeePFPerMonth;
        private final double employeePFThisMonth;
        private final double employerPFPerMonth;
        private final double employerPFThisMonth;
        private final double otherAllowancesPerMonth;
        private final double otherAllowancesThisMonth;
        private final double thisMonthSalary;
        private final double netPay;
        private final double professionalTax;

        public PayrollCalculationResult(double basicPerMonth, double basicThisMonth,
                                     double hraPerMonth, double hraThisMonth,
                                     double employeePFPerMonth, double employeePFThisMonth,
                                     double employerPFPerMonth, double employerPFThisMonth,
                                     double otherAllowancesPerMonth, double otherAllowancesThisMonth,
                                     double thisMonthSalary, double netPay, double professionalTax) {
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

        public double getBasicPerMonth() { return basicPerMonth; }
        public double getBasicThisMonth() { return basicThisMonth; }
        public double getHraPerMonth() { return hraPerMonth; }
        public double getHraThisMonth() { return hraThisMonth; }
        public double getEmployeePFPerMonth() { return employeePFPerMonth; }
        public double getEmployeePFThisMonth() { return employeePFThisMonth; }
        public double getEmployerPFPerMonth() { return employerPFPerMonth; }
        public double getEmployerPFThisMonth() { return employerPFThisMonth; }
        public double getOtherAllowancesPerMonth() { return otherAllowancesPerMonth; }
        public double getOtherAllowancesThisMonth() { return otherAllowancesThisMonth; }
        public double getThisMonthSalary() { return thisMonthSalary; }
        public double getNetPay() { return netPay; }
        public double getProfessionalTax() { return professionalTax; }
    }
}
