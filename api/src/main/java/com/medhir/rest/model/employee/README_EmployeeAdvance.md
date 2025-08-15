# Employee Advance Module

This module provides a complete backend solution for managing employee advance amounts in a Spring Boot application with MongoDB.

## Overview

The Employee Advance module allows you to:
- Store and manage advance amounts for employees on a monthly basis
- **Automatically calculate old advances** from the previous month's balance
- **Automatically calculate balance for next month** based on old advance + new advance - deductions
- Track advance history and maintain accurate balances over time
- Query advance data by employee, month, and year
- Maintain historical records of employee advances

## Architecture

The module follows clean architecture principles with the following components:

### 1. Model (`EmployeeAdvance.java`)
- MongoDB document with compound indexes for efficient querying
- Auto-generated ID format: `{employeeId}_{year}_{month}`
- Fields: 
  - `companyId`: Company identifier for multi-tenant support
  - `oldAdvance`: Automatically calculated from previous month's balance (float)
  - `thisMonthAdvance`: New advance amount for the current month (float)
  - `deductedThisMonth`: Amount deducted/paid back this month (float)
  - `balanceForNextMonth`: Automatically calculated (oldAdvance + thisMonthAdvance - deductedThisMonth) (float)

### 2. DTOs
- **Request DTO**: `EmployeeAdvanceRequestDTO` with validation annotations
  - Requires: `companyId`, `employeeId`, `month`, `year`, `thisMonthAdvance`, `deductedThisMonth`
  - `oldAdvance` and `balanceForNextMonth` are calculated automatically
  - All monetary fields use `float` type for precision
- **Response DTO**: `EmployeeAdvanceResponseDTO` for API responses
  - Includes `companyId` field
  - All monetary fields returned as `float`

### 3. Repository (`EmployeeAdvanceRepository.java`)
- Spring Data MongoDB repository with custom query methods
- Compound indexes for performance optimization
- Methods for CRUD operations and custom queries

### 4. Service (`EmployeeAdvanceService.java`)
- Business logic interface and implementation
- Methods for saving, updating, fetching, and deleting advances
- Comprehensive error handling and logging

### 5. Controller (`EmployeeAdvanceController.java`)
- RESTful API endpoints
- Input validation and proper HTTP status codes
- Comprehensive error handling

### 6. Mapper (`EmployeeAdvanceMapper.java`)
- MapStruct interface for converting between models and DTOs
- Automatic ID generation during mapping

## Database Indexes

The module creates three compound indexes for optimal performance:

1. **`emp_month_year_idx`**: `{employeeId: 1, month: 1, year: 1}`
   - Optimizes queries for specific employee-month-year combinations
   - Used for individual employee advance lookups

2. **`month_year_idx`**: `{month: 1, year: 1}`
   - Optimizes queries for all employees in a specific month-year
   - Used for bulk operations and reporting

3. **`company_month_year_idx`**: `{companyId: 1, month: 1, year: 1}`
   - Optimizes queries for company-specific monthly advances
   - Used for company-wide payroll processing and reporting

## API Endpoints

### 1. Create or Update Advance
```
POST /api/employee-advances/create-or-update
```
- **Creates** new advance if none exists for the employee-month-year combination
- **Updates** existing advance if one already exists
- **Smart Field Updates**: Only updates the fields that are provided in the request
- **Optional Fields**: `thisMonthAdvance` and `deductedThisMonth` are optional
- Automatically calculates `oldAdvance` from previous month
- Automatically calculates `balanceForNextMonth`
- Returns 201 Created for new advances, 200 OK for updates

### 3. Get All Advances for Company and Month
```
GET /api/employee-advances/company/{companyId}/month/{month}/year/{year}
```
- Returns all employee advances for a specific company, month and year
- Useful for company-specific payroll processing and reporting
- Returns 200 OK with list of advances

### 4. Get Advance for Specific Employee
```
GET /api/employee-advances/employee/{employeeId}/month/{month}/year/{year}
```
- Returns advance details for a specific employee in a specific month
- Throws 404 if advance not found
- Returns 200 OK with advance details

## Usage Examples

### Creating a New Advance
```json
POST /api/employee-advances/create-or-update
{
  "companyId": "COMP001",
  "employeeId": "EMP123",
  "month": 8,
  "year": 2025,
  "thisMonthAdvance": 2000.0,
  "deductedThisMonth": 1000.0
}
```

### Updating Only Specific Fields
```json
POST /api/employee-advances/create-or-update
{
  "companyId": "COMP001",
  "employeeId": "EMP123",
  "month": 8,
  "year": 2025,
  "thisMonthAdvance": 2500.0
}
```
*Note: Only `thisMonthAdvance` is provided, `deductedThisMonth` will remain unchanged*

### Response
```json
{
  "id": "EMP123_2025_08",
  "companyId": "COMP001",
  "employeeId": "EMP123",
  "month": 8,
  "year": 2025,
  "oldAdvance": 5000.0,
  "thisMonthAdvance": 2000.0,
  "deductedThisMonth": 1000.0,
  "balanceForNextMonth": 6000.0
}
```

## Validation Rules

- **Company ID**: Required, non-blank string
- **Employee ID**: Required, non-blank string
- **Month**: Required, integer between 1-12
- **Year**: Required, integer >= 2000
- **This Month Advance**: Optional, non-negative float (defaults to 0.0 if not provided)
- **Deducted Amount**: Optional, non-negative float (defaults to 0.0 if not provided)
- **Old Advance**: Automatically calculated from previous month
- **Balance for Next Month**: Automatically calculated (oldAdvance + thisMonthAdvance - deductedThisMonth)

## Error Handling

The module provides comprehensive error handling:
- **400 Bad Request**: Invalid input data
- **404 Not Found**: Advance record not found
- **500 Internal Server Error**: Server-side errors

## Smart Update Behavior

The module intelligently handles partial updates:

### **Create Mode**
- When no advance exists for the employee-month-year combination
- All fields are set with provided values or defaults (0.0 for monetary fields)
- `oldAdvance` is calculated from previous month's balance
- `balanceForNextMonth` is calculated automatically

### **Update Mode**
- When advance already exists for the employee-month-year combination
- Only updates the fields that are provided in the request
- Fields not provided remain unchanged
- `balanceForNextMonth` is recalculated based on current values
- `oldAdvance` remains unchanged (preserves historical data)

### **Example Scenarios**
```
Scenario 1: Create new advance
Request: { "thisMonthAdvance": 2000.0, "deductedThisMonth": 500.0 }
Result: New advance created with both values set

Scenario 2: Update only advance amount
Request: { "thisMonthAdvance": 2500.0 }
Result: Only thisMonthAdvance updated, deductedThisMonth unchanged

Scenario 3: Update only deduction
Request: { "deductedThisMonth": 800.0 }
Result: Only deductedThisMonth updated, thisMonthAdvance unchanged
```

## Integration with Payroll

This module can be integrated with the payroll system to:
- Calculate advance deductions in salary calculations
- Track advance balances over time
- Generate advance reports for payroll processing
- Automatically maintain advance history and balances
- Ensure accurate advance tracking across months

## Automatic Calculation Logic

The module automatically calculates two key fields:

### 1. Old Advance Calculation
- **Source**: Most recent previous advance's `balanceForNextMonth` field
- **Logic**: 
  - Finds the most recent advance that is before the target month/year
  - If previous advance exists: `oldAdvance = mostRecentAdvance.balanceForNextMonth`
  - If no previous advance: `oldAdvance = 0.0`
- **Edge Cases**: 
  - Handles year transitions (December → January)
  - Handles gaps in advance records (e.g., month 6 → month 8 will use month 6's balance)

### 2. Balance for Next Month Calculation
- **Formula**: `balanceForNextMonth = oldAdvance + thisMonthAdvance - deductedThisMonth`
- **Purpose**: Ensures accurate tracking of outstanding advance amounts
- **Usage**: Becomes the `oldAdvance` for the next month

### Example Flow
```
Month 1: oldAdvance=0, thisMonthAdvance=5000, deductedThisMonth=1000, balanceForNextMonth=4000
Month 2: oldAdvance=4000, thisMonthAdvance=2000, deductedThisMonth=1500, balanceForNextMonth=4500
Month 3: oldAdvance=4500, thisMonthAdvance=0, deductedThisMonth=2000, balanceForNextMonth=2500
```

### Gap Handling Example
```
Month 6: oldAdvance=0, thisMonthAdvance=3000, deductedThisMonth=500, balanceForNextMonth=2500
Month 8: oldAdvance=2500, thisMonthAdvance=1000, deductedThisMonth=800, balanceForNextMonth=2700
(Month 7 has no advance record, but Month 8 correctly uses Month 6's balance)
```

## Gap Handling

The module intelligently handles gaps in advance records:

### **Problem Solved**
- **Before**: If month 7 had no advance, month 8 would default to 0.0 for oldAdvance
- **After**: Month 8 correctly uses month 6's balance as the oldAdvance

### **How It Works**
1. **Repository Query**: Uses MongoDB query to find all advances before target month/year
2. **Smart Selection**: Identifies the most recent advance from the available records
3. **Gap Tolerance**: Continues to work correctly even with missing monthly records

### **Use Cases**
- **Monthly Processing**: Regular monthly advance creation
- **Catch-up Processing**: Creating advances for months that were missed
- **Historical Data**: Processing advances for past months in any order
- **Audit Corrections**: Updating specific months without affecting others

## Performance Considerations

- Compound indexes ensure fast queries
- MongoDB's document model allows efficient storage
- Batch operations supported for bulk processing
- Pagination can be added for large datasets
- **Gap handling optimized** with targeted repository queries

## Future Enhancements

Potential improvements could include:
- Company-level filtering
- Advance approval workflows
- Integration with leave management
- Advanced reporting and analytics
- Audit trail for changes
- Bulk import/export functionality
