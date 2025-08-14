package com.medhir.rest.service.leave;

import com.medhir.rest.dto.EmployeeWithLeaveDetailsDTO;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.leave.LeaveBalance;
import com.medhir.rest.repository.leave.LeaveBalanceRepository;
import com.medhir.rest.service.employee.EmployeeService;
import com.medhir.rest.service.settings.DepartmentService;
import com.medhir.rest.service.settings.LeavePolicyService;
import com.medhir.rest.service.settings.LeaveTypeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Month;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaveBalanceService {

    private final LeaveBalanceRepository leaveBalanceRepository;
    private final EmployeeService employeeService;
    private final DepartmentService departmentService;
    private final LeavePolicyService leavePolicyService;
    private final LeaveTypeService leaveTypeService;

    public float calculateMonthlyLeaves(String employeeId) {
        // Get employee's department
        Optional<EmployeeWithLeaveDetailsDTO> employeeOpt = employeeService.getEmployeeById(employeeId);
        if (employeeOpt.isEmpty()) {
            throw new ResourceNotFoundException("Employee not found with ID: " + employeeId);
        }
        var employee = employeeOpt.get();

        // Get department's leave policy
        var department = departmentService.getDepartmentById(employee.getDepartment());
        var leavePolicy = leavePolicyService.getLeavePolicyById(department.getLeavePolicy());
        var leaveTypeId = leavePolicy.getLeaveAllocations().get(0).getLeaveTypeId();
        var leaveType = leaveTypeService.getLeaveTypeById(leaveTypeId).getLeaveTypeName();

        // Find the leave allocation for this leave type
        var leaveAllocation = leavePolicy.getLeaveAllocations().stream()
                .filter(allocation -> {
                    var leaveTypeModel = leaveTypeService.getLeaveTypeById(allocation.getLeaveTypeId());
                    return leaveTypeModel.getLeaveTypeName().equals(leaveType);
                })
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Leave type " + leaveType + " not found in policy"));

        // Get the leave type details for accrual period
        var leaveTypeModel = leaveTypeService.getLeaveTypeById(leaveAllocation.getLeaveTypeId());
        float daysPerYear = (float) leaveAllocation.getDaysPerYear();

        // Calculate monthly leaves based on accrual period
        switch (leaveTypeModel.getAccrualPeriod().toUpperCase()) {
            case "MONTHLY":
                return (float) (daysPerYear / 12.0);
            case "QUARTERLY":
                return (float) (daysPerYear / 4.0);
            case "ANNUALLY":
                return (float) daysPerYear;
            default:
                throw new IllegalArgumentException("Invalid accrual period: " + leaveTypeModel.getAccrualPeriod());
        }
    }

    public LeaveBalance getOrCreateLeaveBalance(String employeeId, String month, int year) {
        // Validate employee exists
        Optional<EmployeeWithLeaveDetailsDTO> employeeOpt = employeeService.getEmployeeById(employeeId);
        if (employeeOpt.isEmpty()) {
            throw new ResourceNotFoundException("Employee not found with ID: " + employeeId);
        }

        // Try to find existing balance
        Optional<LeaveBalance> existingBalance = leaveBalanceRepository.findByEmployeeIdAndMonthAndYear(employeeId, month, year);
        if (existingBalance.isPresent()) {
            return existingBalance.get();
        }

        // Create new balance
        LeaveBalance newBalance = new LeaveBalance();
        newBalance.setEmployeeId(employeeId);
        newBalance.setMonth(month);
        newBalance.setNumericMonth(Month.valueOf(month.toUpperCase()).getValue());
        newBalance.setYear(year);

        // Calculate earned leaves based on policy
        float earnedLeaves = calculateMonthlyLeaves(employeeId);
        newBalance.setLeavesEarnedInThisMonth(earnedLeaves);
        newBalance.setCompOffEarnedInThisMonth(0.0f);
        newBalance.setLeavesTakenInThisMonth(0.0f);

        // Get previous month's balance
        LeaveBalance previousBalance = getPreviousMonthBalance(employeeId, month, year);

        if (previousBalance == null) {
            // Case 1: No previous balance exists
            newBalance.setLeavesCarryForwardedFromPreviousMonth(0.0f);
            newBalance.setCompOffCarryForwardedFromPreviousMonth(0.0f);
        } else {
            // Case 2: Previous balance exists - Calculate carry forward
            float totalCompOff = previousBalance.getCompOffEarnedInThisMonth() + previousBalance.getCompOffCarryForwardedFromPreviousMonth();
            float totalAnnual = previousBalance.getLeavesEarnedInThisMonth() + previousBalance.getLeavesCarryForwardedFromPreviousMonth();
            float leavesTaken = previousBalance.getLeavesTakenInThisMonth();

            // First deduct from comp-off
            if (leavesTaken <= totalCompOff) {
                // All leaves taken from comp-off
                newBalance.setCompOffCarryForwardedFromPreviousMonth(totalCompOff - leavesTaken);
                newBalance.setLeavesCarryForwardedFromPreviousMonth(totalAnnual);
            } else {
                // Comp-off fully used, remaining from annual
                newBalance.setCompOffCarryForwardedFromPreviousMonth(0.0f);
                newBalance.setLeavesCarryForwardedFromPreviousMonth(totalAnnual - (leavesTaken - totalCompOff));
            }
        }

        return leaveBalanceRepository.save(newBalance);
    }

    private LeaveBalance getPreviousMonthBalance(String employeeId, String currentMonth, int year) {
        Month month = Month.valueOf(currentMonth.toUpperCase());
        int previousMonthValue = month.getValue() - 1;
        int previousYear = year;

        if (previousMonthValue == 0) {
            previousMonthValue = 12;
            previousYear--;
        }

        return leaveBalanceRepository.findByEmployeeIdAndNumericMonthAndYear(employeeId, previousMonthValue, previousYear)
                .orElse(null);
    }

    public LeaveBalance getCurrentMonthBalance(String employeeId) {
        LocalDate now = LocalDate.now();
        return getOrCreateLeaveBalance(employeeId, now.getMonth().toString(), now.getYear());
    }

    /**
     * Update leave balance for attendance processing
     * @param employeeId Employee ID
     * @param year Year
     * @param month Month (1-12)
     * @param amount Amount to add/subtract
     * @param isAdding true to add, false to subtract
     */
    public void updateLeaveBalance(String employeeId, int year, int month, float amount, boolean isAdding) {
        try {
            // Get the month name from numeric month
            String monthName = Month.of(month).toString();
            
            // Get or create leave balance for the month
            LeaveBalance leaveBalance = getOrCreateLeaveBalance(employeeId, monthName, year);
            
            float currentLeavesTaken = leaveBalance.getLeavesTakenInThisMonth();
            
            if (isAdding) {
                leaveBalance.setLeavesTakenInThisMonth(currentLeavesTaken + amount);
                log.info("Added {} leaves to balance for employee {} in {}-{} (new total: {})", 
                         amount, employeeId, year, month, leaveBalance.getLeavesTakenInThisMonth());
            } else {
                leaveBalance.setLeavesTakenInThisMonth(currentLeavesTaken - amount);
                log.info("Subtracted {} leaves from balance for employee {} in {}-{} (new total: {})", 
                         amount, employeeId, year, month, leaveBalance.getLeavesTakenInThisMonth());
            }
            
            leaveBalanceRepository.save(leaveBalance);
            
        } catch (Exception e) {
            log.error("Error updating leave balance for employee {} in {}-{}: {}", 
                     employeeId, year, month, e.getMessage());
            throw new RuntimeException("Failed to update leave balance", e);
        }
    }

} 