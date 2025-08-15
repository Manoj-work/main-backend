# Payroll System Documentation

## Overview
The Payroll System is a comprehensive solution for calculating employee salaries, managing arrears, handling PF calculations, and generating payslips. It integrates with attendance, leave management, and employee advance systems to provide accurate payroll calculations.

## Architecture

### Core Components
- **PayrollService**: Main service interface
- **PayrollServiceImpl**: Implementation of payroll logic
- **PayrollModel**: Data model for payroll records
- **PayrollRepository**: Data access layer
- **PayrollMapper**: Object mapping between DTOs and models

### Dependencies
- **ArrearsService**: For fetching arrears data
- **EmployeeAdvanceService**: For advance adjustments
- **LeaveBalanceService**: For leave calculations
- **CompanyPayrollSettings**: For company-specific payroll rules

## Payroll Calculation Flow

### 1. Payroll Generation Process

```mermaid
graph TD
    A[Start Payroll Generation] --> B[Validate Dates]
    B --> C[Check Generation Status]
    C --> D[Fetch Active Employees]
    D --> E[Calculate Each Employee Payroll]
    E --> F[Save Payroll Records]
    F --> G[Generate Leave Balances]
    G --> H[Update Status]
    H --> I[Return Results]
```

#### 1.1 Date Validation
- **Enablement Date**: Payroll can only be generated after a specific date in the month
- **Freeze Date**: Payroll generation is frozen after a certain number of days
- **Previous Month**: Only previous month payroll can be generated

#### 1.2 Employee Filtering
- Employees must be active in the target month
- Based on joining date (must have joined before month end)
- Excludes terminated employees

### 2. Individual Employee Payroll Calculation

#### 2.1 Paid Days Calculation
```java
// Calculate paid days from attendance records
PaidDaysResult calculatePaidDays(EmployeeModel employee, int year, int month, int daysInMonth)
```

**Paid Days Logic:**
- **Present Days**: Working hours ≥ 8 hours
- **Half Days**: Working hours 4-8 hours
- **Holiday Days**: Marked as holidays in attendance
- **Leave Days**: Approved leaves (full day = 1.0, half day = 0.5)
- **NA Days**: Days before joining date

**Attendance Rules:**
- Holiday = Paid day
- Full day leave = Paid day
- Half day leave with ≥4 hours = Paid day
- Half day leave with <4 hours = Half day
- Working hours ≥8 = Present (paid)
- Working hours 4-8 = Half day
- Working hours <4 = Absent

#### 2.2 Salary Components Calculation

##### 2.2.1 Pre-calculated Components (from EmployeeModel.SalaryDetails)
```java
// Get pre-calculated salary components from employee model
float basicPerMonth = employee.getSalaryDetails().getBasicSalary();
float hraPerMonth = employee.getSalaryDetails().getHra();
float otherAllowancesPerMonth = employee.getSalaryDetails().getAllowances();
```

##### 2.2.2 PF Calculation (Conditional)
```java
// Only calculate PF if employee is enrolled
if (employee.isPfEnrolled()) {
    // Get PF percentages from company settings
    float employeePfPercentage = companySettings.getEmployeePfPercentage(); // Default: 12%
    float employerPfPercentage = companySettings.getEmployerPfPercentage(); // Default: 12%
    float pfCap = companySettings.getPfCap(); // Default: 1800
    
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
}
```

**PF Logic:**
- **Employee PF**: Calculated from `basicThisMonth` using company PF percentage (default: 12%)
- **Employer PF**: Calculated from `basicThisMonth` using company PF percentage (default: 12%)
- **PF Capping**: Applied from company settings (default: ₹1800)
- **Condition**: Only if `employee.isPfEnrolled() = true`
- **Source**: PF percentages and caps from `CompanyPayrollSettings`
- **Calculation**: `(basicThisMonth * pfPercentage) / 100` then capped

##### 2.2.3 This Month Calculations (Pro-rated)
```java
// Calculate this month's components based on paid days
float basicThisMonth = (basicPerMonth / daysInMonth) * paidDays;
float hraThisMonth = (hraPerMonth / daysInMonth) * paidDays;
float otherAllowancesThisMonth = (otherAllowancesPerMonth / daysInMonth) * paidDays;

// PF is calculated from basicThisMonth (not pro-rated from monthly values)
// See PF Calculation section above for details
```

#### 2.3 Reimbursements
```java
// Calculate pro-rated reimbursements
float fuelReimbursementThisMonth = (fuelReimbursements / daysInMonth) * paidDays;
float phoneReimbursementThisMonth = (phoneReimbursements / daysInMonth) * paidDays;
```

#### 2.4 Arrears Integration
```java
// Fetch arrears for the current month
var arrearsResponse = arrearsService.getArrearsByEmployeeAndMonth(
    employeeId, companyId, month, year
);

float arrearsPaid = arrearsResponse.getArrearsPaid();
float arrearsDeducted = arrearsResponse.getArrearsDeducted();
```

**Arrears Logic:**
- **Arrears Paid**: Added to net pay and total earnings
- **Arrears Deducted**: Subtracted from net pay and added to total deductions
- **Error Handling**: Continues with 0 arrears if fetching fails

#### 2.5 Advance Adjustments
```java
// Fetch advance adjustment from EmployeeAdvance
var advanceResponse = employeeAdvanceService.getAdvanceForEmployee(employeeId, month, year);
float advanceAdjusted = advanceResponse.getDeductedThisMonth();
float salaryAdvanceBalance = advanceResponse.getBalanceForNextMonth();
```

#### 2.6 Professional Tax
```java
// Calculate professional tax using company settings
float professionalTax = calculateProfessionalTaxFromCompanySettings(monthlyCTC, companySettings);
```

**Professional Tax Logic:**
- Based on monthly CTC thresholds
- Company-specific amounts
- Falls back to default values if no company settings

### 3. Total Earnings Calculation

#### 3.1 Per Month Earnings
```java
// Monthly recurring components (NO arrears)
float totalEarningsPerMonth = monthlyCTC + fuelReimbursements + phoneReimbursements;
```

#### 3.2 This Month Earnings
```java
// Month-specific earnings including arrears
float totalEarningsThisMonth = thisMonthSalary + fuelReimbursementThisMonth + 
                               phoneReimbursementThisMonth + arrearsPaid;
```

**Key Difference:**
- **Per Month**: Standard monthly structure (recurring)
- **This Month**: Actual month earnings including one-time additions (arrears)

### 4. Net Pay Calculation

```java
// Calculate net pay including all components
float netPay = calculationResult.getNetPay() + 
               fuelReimbursementThisMonth + 
               phoneReimbursementThisMonth - 
               advanceAdjusted + 
               arrearsPaid - 
               arrearsDeducted;
```

**Net Pay Formula:**
```
Net Pay = This Month Salary 
        + Fuel Reimbursement 
        + Phone Reimbursement 
        - Advance Adjusted 
        + Arrears Paid 
        - Arrears Deducted
```

### 5. Total Deductions Calculation

```java
// Total deductions including arrears
.totalDeductions(roundedEmployerPFThisMonth + 
                roundedEmployeePFThisMonth + 
                roundedProfessionalTax + 
                0 + // TDS (to be implemented later)
                (int) Math.round(advanceAdjusted) + 
                (int) Math.round(arrearsDeducted))
```

**Deductions Breakdown:**
- Employer PF Contribution
- Employee PF Contribution  
- Professional Tax
- Advance Adjusted
- Arrears Deducted
- TDS (placeholder for future implementation)

## Validation Logic

### 1. Monthly Components Validation
```java
// Validate monthly components add up to monthly CTC
int calculatedMonthlyCTC = basicPerMonth + hraPerMonth + otherAllowancesPerMonth;

// Add PF components only if employee is PF enrolled
if (isPfEnrolled) {
    // PF is calculated from basicPerMonth using company settings
    float employeePfPercentage = companySettings.getEmployeePfPercentage();
    float employerPfPercentage = companySettings.getEmployerPfPercentage();
    float pfCap = companySettings.getPfCap();
    
    float employeePFPerMonth = (basicPerMonth * employeePfPercentage) / 100.0f;
    float employerPFPerMonth = (basicPerMonth * employerPfPercentage) / 100.0f;
    
    // Apply PF capping
    if (employeePFPerMonth > pfCap) employeePFPerMonth = pfCap;
    if (employerPFPerMonth > pfCap) employerPFPerMonth = pfCap;
    
    calculatedMonthlyCTC += employerPFPerMonth + employeePFPerMonth;
}

boolean monthlyComponentsValid = Math.abs(calculatedMonthlyCTC - monthlyCTC) <= 1;
```

### 2. This Month Salary Validation
```java
// Validate this month salary calculation
int expectedThisMonthSalary = (monthlyCTC * paidDays) / daysInMonth;
boolean thisMonthSalaryValid = Math.abs(expectedThisMonthSalary - thisMonthSalary) <= 1;
```

### 3. Net Pay Validation
```java
// Validate net pay calculation including arrears
// PF is calculated from basicThisMonth using company settings
float employeePfPercentage = companySettings.getEmployeePfPercentage();
float employerPfPercentage = companySettings.getEmployerPfPercentage();
float pfCap = companySettings.getPfCap();

float basicThisMonth = (basicPerMonth * paidDays) / daysInMonth;
float employeePFThisMonth = (basicThisMonth * employeePfPercentage) / 100.0f;
float employerPFThisMonth = (basicThisMonth * employerPfPercentage) / 100.0f;

// Apply PF capping
if (employeePFThisMonth > pfCap) employeePFThisMonth = pfCap;
if (employerPFThisMonth > pfCap) employerPFThisMonth = pfCap;

int expectedNetPay = thisMonthSalary - employeePFThisMonth - employerPFThisMonth - 
                     professionalTax + phoneReimbursementThisMonth + 
                     fuelReimbursementThisMonth + arrearsPaid - arrearsDeducted;
boolean netPayValid = Math.abs(expectedNetPay - netPay) <= 1;
```

**Tolerance:**
- 1 rupee difference allowed due to rounding
- All validations must pass for payroll to be saved

## Leave Balance Integration

### 1. Current Month Leave Balance
- Calculates total leave utilized from attendance records
- Updates existing balance or creates new one
- Sets carry forward from previous month

### 2. Next Month Leave Balance
- Generates leave balance for next month
- Carries forward unused leaves from current month
- Deletes existing balance before creating new one

## Payslip Generation

### 1. Payslip Fields
- **Employee Details**: Name, ID, joining date, designation, PAN, UAN
- **Payroll Period**: Year, month, company
- **Attendance Summary**: Days in month, paid days, loss of pay days
- **Leave Summary**: Leaves taken, earned, comp-off, balances
- **Earnings**: Basic, HRA, PF, allowances, reimbursements
- **Deductions**: PF, professional tax, advance, arrears
- **Final Amounts**: Net pay, total earnings, total deductions

### 2. Arrears in Payslip
- **Arrears Paid**: Amount added to salary
- **Arrears Deducted**: Amount deducted from salary
- **Total Deductions**: Sum of all deductions including arrears

## Error Handling

### 1. Graceful Degradation
- **Arrears Fetch Failure**: Continues with 0 arrears
- **Advance Fetch Failure**: Continues with 0 advance
- **Leave Balance Failure**: Continues with 0 leave information

### 2. Validation Failures
- **Invalid Paid Days**: Returns null, skips employee
- **Calculation Mismatch**: Returns null, skips employee
- **Missing Attendance**: Returns null, skips employee

### 3. Logging
- Comprehensive logging at each step
- Error details for debugging
- Success/failure tracking

## Performance Considerations

### 1. Batch Processing
- Processes all employees in a single request
- Individual failure doesn't stop entire batch
- Status tracking for large batches

### 2. Database Operations
- Bulk save operations where possible
- Efficient queries for attendance and leave data
- Indexed fields for performance

### 3. Memory Management
- Stream processing for large datasets
- Lazy loading of related entities
- Efficient object mapping

## Security and Authorization

### 1. Role-based Access
- **COMPANY_HEAD**: Access to all payrolls
- **HR Department**: Access to employees reporting to them
- **Other Departments**: Access to non-HR employees

### 2. Payslip Authorization
- `sendPayslips` flag controls payslip visibility
- Must be explicitly set to true
- Prevents unauthorized payslip access

## Configuration

### 1. Company Payroll Settings
- Basic salary percentage
- HRA percentage
- PF percentages and caps
- Professional tax thresholds
- Payroll generation dates

### 2. Default Values
- Fallback settings when company-specific not found
- Standard percentages and amounts
- Configurable thresholds

## Future Enhancements

### 1. TDS Implementation
- Tax Deduction at Source calculation
- Integration with tax slabs
- Year-to-date calculations

### 2. Additional Deductions
- Loan repayments
- Insurance premiums
- Other statutory deductions

### 3. Advanced Features
- Bonus calculations
- Incentive schemes
- Multiple salary structures

## Testing

### 1. Unit Tests
- Individual method testing
- Mock dependencies
- Edge case coverage

### 2. Integration Tests
- End-to-end payroll generation
- Database integration
- Service interactions

### 3. Validation Tests
- Calculation accuracy
- Business rule compliance
- Error handling

## Monitoring and Maintenance

### 1. Health Checks
- Service availability
- Database connectivity
- External service dependencies

### 2. Performance Metrics
- Processing time per employee
- Memory usage
- Database query performance

### 3. Error Tracking
- Failed payroll generations
- Validation failures
- External service errors

## Conclusion

The Payroll System provides a robust, scalable solution for employee salary calculations with comprehensive integration of attendance, leave, arrears, and advance systems. The conditional PF calculation, arrears integration, and detailed validation ensure accurate payroll processing while maintaining flexibility for different company configurations.

## Recent Updates

### PF Calculation Enhancement (Latest)
- **PF Source**: Now calculated from `basicThisMonth` (pro-rated basic salary) instead of pre-calculated employee model values
- **Company Settings**: Uses PF percentages and caps from `CompanyPayrollSettings` for company-specific configurations
- **Calculation Method**: `(basicThisMonth * pfPercentage) / 100` then applies PF cap
- **Benefits**: 
  - More accurate pro-rated PF calculations based on actual working days
  - Company-specific PF configurations
  - Consistent with statutory PF calculation requirements
  - Better handling of partial month scenarios
