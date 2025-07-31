package com.medhir.rest.service.payroll;

import com.medhir.rest.dto.payroll.PayrollRequestDTO;
import com.medhir.rest.dto.payroll.PayrollResponseDTO;
import com.medhir.rest.mapper.payroll.PayrollMapper;
import com.medhir.rest.model.attendance.AttendanceSummaryModel;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.model.leave.LeaveBalance;
import com.medhir.rest.model.leave.LeaveModel;
import com.medhir.rest.model.payroll.PayrollModel;
import com.medhir.rest.repository.attendance.AttendanceRepository;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.repository.leave.LeaveBalanceRepository;
import com.medhir.rest.repository.leave.LeaveRepository;
import com.medhir.rest.repository.payroll.PayrollRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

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

    @Override
    public void generatePayroll(PayrollRequestDTO requestDTO) {
        log.info("Starting payroll generation for company: {}, year: {}, month: {}", 
                requestDTO.getCompanyId(), requestDTO.getYear(), requestDTO.getMonth());

        // 1. Fetch all employees of that company who were active in that month
        List<EmployeeModel> employees = getActiveEmployeesForMonth(
                requestDTO.getCompanyId(), 
                requestDTO.getYear(), 
                requestDTO.getMonth()
        );

        log.info("Found {} active employees for payroll generation", employees.size());

        for (EmployeeModel employee : employees) {
            try {
                PayrollModel payrollModel = calculateEmployeePayroll(employee, requestDTO.getYear(), requestDTO.getMonth());
                payrollRepository.save(payrollModel);
                log.info("Generated payroll for employee: {}", employee.getEmployeeId());
            } catch (Exception e) {
                log.error("Error generating payroll for employee: {}", employee.getEmployeeId(), e);
            }
        }
    }

    @Override
    public List<PayrollResponseDTO> getPayrolls(String companyId, int year, int month) {
        List<PayrollModel> models = payrollRepository
            .findByCompanyIdAndYearAndMonth(companyId, year, month);

        return models.stream()
            .map(payrollMapper::toDTO)
            .collect(Collectors.toList());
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
        
        // Get actual days in the month
        YearMonth yearMonth = YearMonth.of(year, month);
        int daysInMonth = yearMonth.lengthOfMonth();
        
        // 2. Calculate paid days from attendance and leaves
        double paidDays = calculatePaidDays(employeeId, year, month);
        
        // 3. Get salary details from employee
        double monthlyCTC = employee.getSalaryDetails().getMonthlyCtc();
        
        // 4. Calculate salary components
        PayrollCalculationResult calculation = calculateSalaryComponents(monthlyCTC, paidDays, daysInMonth);
        
        // 5. Build and return payroll model
        return PayrollModel.builder()
                .id("payroll_" + employeeId + "_" + month + "_" + year)
                .companyId(employee.getCompanyId())
                .employeeId(employeeId)
                .year(year)
                .month(month)
                .paidDays(paidDays)
                .monthlyCTC(monthlyCTC)
                .basicPerMonth(calculation.getBasicPerMonth())
                .basicThisMonth(calculation.getBasicThisMonth())
                .hraPerMonth(calculation.getHraPerMonth())
                .hraThisMonth(calculation.getHraThisMonth())
                .employerPFPerMonth(calculation.getEmployerPFPerMonth())
                .employerPFThisMonth(calculation.getEmployerPFThisMonth())
                .employeePFPerMonth(calculation.getEmployeePFPerMonth())
                .employeePFThisMonth(calculation.getEmployeePFThisMonth())
                .otherAllowancesPerMonth(calculation.getOtherAllowancesPerMonth())
                .otherAllowancesThisMonth(calculation.getOtherAllowancesThisMonth())
                .thisMonthSalary(calculation.getThisMonthSalary())
                .phoneReimbursement(0.0) // TODO: Fetch from employee details or settings
                .fuelReimbursement(0.0) // TODO: Fetch from employee details or settings
                .arrears(0.0) // TODO: Calculate from previous months
                .professionalTax(0.0) // TODO: Fetch from settings based on salary slab
                .employerPFDeduction(calculation.getEmployerPFThisMonth())
                .employeePFDeduction(calculation.getEmployeePFThisMonth())
                .advanceAdjusted(0.0) // TODO: Fetch from advance records
                .otherDeductions(0.0) // TODO: Fetch from other deduction records
                .netPay(calculation.getNetPay())
                .build();
    }

    /**
     * Calculate paid days from attendance and approved leaves
     */
    private double calculatePaidDays(String employeeId, int year, int month) {
        double paidDays = 0.0;
        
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
                    // Count paid days from attendance
                    for (AttendanceSummaryModel.DayAttendanceMeta dayMeta : monthAttendance.getDays().values()) {
                        String statusCode = dayMeta.getStatusCode();
                        if ("P".equals(statusCode) || "H".equals(statusCode)) {
                            paidDays += 1.0; // Full day
                        } else if ("P/A".equals(statusCode)) {
                            paidDays += 0.5; // Half day
                        }
                    }
                }
            }
        }
        
        // Add approved leaves for the month from LeaveBalance
        double approvedLeaveDays = getApprovedLeaveDaysFromBalance(employeeId, year, month);
        paidDays += approvedLeaveDays;
        
        log.info("Employee: {}, Paid days: {} (attendance: {}, leaves: {})", 
                employeeId, paidDays, paidDays - approvedLeaveDays, approvedLeaveDays);
        
        return paidDays;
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
    private PayrollCalculationResult calculateSalaryComponents(double monthlyCTC, double paidDays, int daysInMonth) {
        // Calculate this month's salary based on paid days
        double thisMonthSalary = (monthlyCTC / daysInMonth) * paidDays;
        
        // Calculate basic salary (40% of monthly CTC)
        double basicPerMonth = monthlyCTC * 0.4;
        double basicThisMonth = (basicPerMonth / daysInMonth) * paidDays;
        
        // Calculate HRA (40% of basic)
        double hraPerMonth = basicPerMonth * 0.4;
        double hraThisMonth = basicThisMonth * 0.4;
        
        // Calculate PF contributions (12% of basic each, but capped)
        double employeePFPerMonth = basicPerMonth * 0.12;
        double employerPFPerMonth = basicPerMonth * 0.12;
        
        // Apply PF capping (₹1,800 per month)
        double pfCap = 1800.0;
        if (employeePFPerMonth > pfCap) {
            employeePFPerMonth = pfCap;
        }
        if (employerPFPerMonth > pfCap) {
            employerPFPerMonth = pfCap;
        }

        double employeePFThisMonth = basicThisMonth * 0.12;
        double employerPFThisMonth = basicThisMonth * 0.12;

        // Apply PF capping (₹1,800 per month)
        if (employeePFThisMonth > pfCap) {
            employeePFThisMonth = pfCap;
        }
        if (employerPFThisMonth > pfCap) {
            employerPFThisMonth = pfCap;
        }
        
        // Calculate other allowances
        double otherAllowancesPerMonth = monthlyCTC - (basicPerMonth + employeePFPerMonth + employerPFPerMonth);
        double otherAllowancesThisMonth = thisMonthSalary -(basicThisMonth + hraThisMonth+ employeePFThisMonth + employerPFThisMonth);
        
        // Calculate net pay
        double professionalTax = 0.0; // TODO: Make this configurable
        double advanceAdjusted = 0.0; // TODO: Fetch from advance records
        double otherDeductions = 0.0; // TODO: Fetch from other deduction records
        
        // Net pay = This month salary - Employee PF - Professional Tax - Advance - Other deductions
        double netPay = thisMonthSalary - employeePFThisMonth - professionalTax - advanceAdjusted - otherDeductions;
        
        return new PayrollCalculationResult(
                basicPerMonth, basicThisMonth,
                hraPerMonth, hraThisMonth,
                employeePFPerMonth, employeePFThisMonth,
                employerPFPerMonth, employerPFThisMonth,
                otherAllowancesPerMonth, otherAllowancesThisMonth,
                thisMonthSalary, netPay
        );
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

        public PayrollCalculationResult(double basicPerMonth, double basicThisMonth,
                                     double hraPerMonth, double hraThisMonth,
                                     double employeePFPerMonth, double employeePFThisMonth,
                                     double employerPFPerMonth, double employerPFThisMonth,
                                     double otherAllowancesPerMonth, double otherAllowancesThisMonth,
                                     double thisMonthSalary, double netPay) {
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
    }
}
