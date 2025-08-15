# Arrears API Documentation

## Overview
The Arrears API provides comprehensive functionality for managing employee arrears in the Nayati backend system. It follows a layered architecture pattern and implements industry best practices.

## Architecture
The API follows a clean, layered architecture:

- **Model**: `Arrears` entity with MongoDB annotations
- **DTO**: Request and Response Data Transfer Objects
- **Repository**: Data access layer with custom query methods
- **Service**: Business logic layer with validation and error handling
- **Controller**: REST API endpoints
- **Mapper**: MapStruct-based object mapping
- **Exception**: Global exception handling

## Features
- ✅ Create or update arrears for employees monthly
- ✅ Fetch all employees' arrears for a specific month/year
- ✅ Fetch individual employee arrears history
- ✅ Fetch arrears for a specific employee in a particular month
- ✅ Comprehensive validation and error handling
- ✅ MongoDB integration with proper indexing

## Data Model

### Arrears Entity
```java
public class Arrears {
    private String id;                    // MongoDB document ID
    private String employeeId;            // Employee identifier
    private String companyId;             // Company identifier
    private Integer month;                // Month (1-12)
    private Integer year;                 // Year
    private Float arrearsPaid;            // Arrears amount paid
    private Float arrearsDeducted;        // Arrears amount deducted
    private String arrearsId;             // Composite arrears identifier
}
```

### DTOs
- **ArrearsRequestDTO**: For creating/updating arrears
- **ArrearsResponseDTO**: For API responses

## API Endpoints

### 1. Create/Update Arrears
**POST** `/api/arrears`

Creates new arrears or updates existing ones for a specific employee, company, month, and year.

**Request Body:**
```json
{
    "employeeId": "EMP001",
    "companyId": "COMP001",
    "month": 12,
    "year": 2024,
    "arrearsPaid": 5000.0,
    "arrearsDeducted": 1000.0
}
```

**Response:**
```json
{
    "id": "507f1f77bcf86cd799439011",
    "employeeId": "EMP001",
    "companyId": "COMP001",
    "month": 12,
    "year": 2024,
    "arrearsPaid": 5000.0,
    "arrearsDeducted": 1000.0
}
```

### 2. Get Arrears by Company, Month, and Year
**GET** `/api/arrears/company/{companyId}/month/{month}/year/{year}`

Fetches all employees' arrears for a specific month and year within a company.

**Path Parameters:**
- `companyId`: Company identifier
- `month`: Month (1-12)
- `year`: Year

**Response:**
```json
[
    {
        "id": "507f1f77bcf86cd799439011",
        "employeeId": "EMP001",
        "companyId": "COMP001",
        "month": 12,
        "year": 2024,
        "arrearsPaid": 5000.0,
        "arrearsDeducted": 1000.0
    },
    {
        "id": "507f1f77bcf86cd799439012",
        "employeeId": "EMP002",
        "companyId": "COMP001",
        "month": 12,
        "year": 2024,
        "arrearsPaid": 3000.0,
        "arrearsDeducted": 500.0
    }
]
```

### 3. Get Employee Arrears History
**GET** `/api/arrears/employee/{employeeId}`

Fetches the complete arrears history for a specific employee, ordered by year and month (descending).

**Path Parameters:**
- `employeeId`: Employee identifier

**Response:**
```json
[
    {
        "id": "507f1f77bcf86cd799439011",
        "employeeId": "EMP001",
        "companyId": "COMP001",
        "month": 12,
        "year": 2024,
        "arrearsPaid": 5000.0,
        "arrearsDeducted": 1000.0
    },
    {
        "id": "507f1f77bcf86cd799439013",
        "employeeId": "EMP001",
        "companyId": "COMP001",
        "month": 11,
        "year": 2024,
        "arrearsPaid": 3000.0,
        "arrearsDeducted": 500.0
    }
]
```

### 4. Get Arrears by Employee and Month
**GET** `/api/arrears/employee/{employeeId}/company/{companyId}/month/{month}/year/{year}`

Fetches arrears for a specific employee in a particular month and year.

**Path Parameters:**
- `employeeId`: Employee identifier
- `companyId`: Company identifier
- `month`: Month (1-12)
- `year`: Year

**Response:**
```json
{
    "id": "507f1f77bcf86cd799439011",
    "employeeId": "EMP001",
    "companyId": "COMP001",
    "month": 12,
    "year": 2024,
    "arrearsPaid": 5000.0,
    "arrearsDeducted": 1000.0
}
```

## Business Logic

### Create/Update Logic
1. **Validation**: Validates all required fields and constraints
2. **Employee Check**: Verifies employee exists in the system
3. **Duplicate Check**: Checks if arrears already exist for the same employee, company, month, and year
4. **Update vs Create**: Updates existing record or creates new one
5. **Arrears ID**: Automatically generates composite arrears identifier

## Database Design

### MongoDB Collection: `arrears`

### Indexes
- **Primary Key**: `_id` (MongoDB default)
- **Unique Index**: `arrearsId` (composite of employeeId + companyId + month + year)
- **Query Indexes**: 
  - `employeeId` (for employee history queries)
  - `companyId` (for company-wide queries)
  - `month` and `year` (for monthly queries)

### Unique Constraints
- Only one arrears record per employee per company per month per year
- Automatic upsert behavior (update if exists, create if not)

## Error Handling

### HTTP Status Codes
- **200 OK**: Successful GET operations
- **201 Created**: Successful POST operations
- **400 Bad Request**: Validation errors or invalid data
- **404 Not Found**: Resource not found
- **500 Internal Server Error**: Server-side errors

### Error Response Format
```json
{
    "timestamp": "2024-12-19T10:30:00.000+00:00",
    "status": 400,
    "error": "Bad Request",
    "message": "Month must be between 1 and 12",
    "path": "/api/arrears"
}
```

## Validation Rules

### ArrearsRequestDTO Validation
- `employeeId`: Required, non-empty string
- `companyId`: Required, non-empty string
- `month`: Required, integer between 1 and 12
- `year`: Required, integer >= 1900
- `arrearsPaid`: Optional, float >= 0
- `arrearsDeducted`: Optional, float >= 0

## Usage Examples

### Creating Monthly Arrears
```bash
curl -X POST http://localhost:8080/api/arrears \
  -H "Content-Type: application/json" \
  -d '{
    "employeeId": "EMP001",
    "companyId": "COMP001",
    "month": 12,
    "year": 2024,
    "arrearsPaid": 5000.0,
    "arrearsDeducted": 1000.0
  }'
```

### Fetching Company Monthly Arrears
```bash
curl -X GET "http://localhost:8080/api/arrears/company/COMP001/month/12/year/2024"
```

### Fetching Employee Arrears History
```bash
curl -X GET "http://localhost:8080/api/arrears/employee/EMP001"
```

### Fetching Employee Arrears for Specific Month
```bash
curl -X GET "http://localhost:8080/api/arrears/employee/EMP001/company/COMP001/month/12/year/2024"
```

## Testing

The API includes comprehensive unit tests covering:
- ✅ Arrears creation
- ✅ Arrears updates
- ✅ Fetching by company/month/year
- ✅ Fetching by employee
- ✅ Fetching by employee and month
- ✅ Error scenarios
- ✅ Validation rules

Run tests with:
```bash
./gradlew test
```

## Dependencies

- **Spring Boot**: Web framework
- **Spring Data MongoDB**: Database integration
- **MapStruct**: Object mapping
- **Lombok**: Code generation
- **Jakarta Validation**: Input validation
- **JUnit 5**: Testing framework

## Performance Considerations

- **Indexing**: Proper MongoDB indexes for efficient queries
- **Pagination**: Ready for future pagination implementation
- **Caching**: Can be easily extended with Redis caching
- **Batch Operations**: Repository supports batch operations

## Security

- **Input Validation**: Comprehensive validation on all inputs
- **SQL Injection Protection**: MongoDB driver protection
- **CORS**: Configured for cross-origin requests
- **Authentication**: Ready for JWT integration

## Future Enhancements

- [ ] Pagination support for large datasets
- [ ] Bulk import/export functionality
- [ ] Advanced filtering and search
- [ ] Audit logging
- [ ] Real-time notifications
- [ ] Reporting and analytics
- [ ] Integration with payroll system

## Support

For questions or issues with the Arrears API, please contact the development team or create an issue in the project repository.
