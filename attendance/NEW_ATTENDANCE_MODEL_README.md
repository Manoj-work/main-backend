# New Attendance Model Structure

This document describes the new attendance model that follows a date-wise approach where each document represents attendance for all employees on a single day.

## Model Structure

### DateWiseAttendance
The main model that stores attendance data for all employees for a single day.

**Location**: `src/main/java/com/medhir/Attendance/model/newmodel/DateWiseAttendance.java`

**Document Structure**:
```json
{
  "_id": "attendance_2025_08_03",
  "year": 2025,
  "month": 8,
  "day": 3,
  "employeeAttendance": {
    "TES105": {
      "firstCheckIn": null,
      "lastCheckOut": null,
      "workingHours": 0,
      "holiday": false,
      "leaveUtilized": true,
      "activity": [
        {
          "updatedBy": "TES105",
          "updatedAt": "2025-08-03T10:00:00",
          "type": "manual",
          "hours": 0
        }
      ]
    },
    "TES106": {
      "firstCheckIn": null,
      "lastCheckOut": null,
      "workingHours": 0,
      "holiday": true,
      "leaveUtilized": false,
      "activity": [
        {
          "updatedBy": "HR001",
          "updatedAt": "2025-08-03T08:00:00",
          "type": "regularization",
          "hours": 0
        }
      ]
    }
  }
}
```

## Key Features

### 1. Date-wise Storage
- Each document represents one day's attendance for all employees
- Document ID format: `attendance_YYYY_MM_DD`
- Efficient for querying daily attendance data

### 2. Employee Attendance Structure
- `firstCheckIn`: First check-in time of the day
- `lastCheckOut`: Last check-out time of the day
- `workingHours`: Total working hours for the day
- `holiday`: Whether the day is a holiday for this employee
- `leaveUtilized`: Whether leave was utilized on this day
- `activity`: Array of all attendance activities/updates

### 3. Activity Tracking
Each activity record contains:
- `updatedBy`: Who made the change
- `updatedAt`: When the change was made
- `type`: Type of activity ("manual", "regularization", "checkin", "checkout")
- `hours`: Hours associated with this activity

## API Endpoints

### Base URL: `/api/v2/attendance`

#### GET Endpoints
- `GET /date/{year}/{month}/{day}` - Get attendance for a specific date
- `GET /employee/{employeeId}/date/{year}/{month}/{day}` - Get specific employee's attendance for a date
- `GET /employee/{employeeId}/month/{year}/{month}` - Get employee's monthly attendance
- `GET /stats/month/{year}/{month}` - Get monthly attendance statistics

#### POST Endpoints
- `POST /checkin` - Update employee check-in
- `POST /checkout` - Update employee check-out
- `POST /manual` - Manual attendance update
- `POST /regularization` - Regularization attendance update

#### DELETE Endpoints
- `DELETE /employee/{employeeId}/date/{year}/{month}/{day}` - Delete employee attendance for a date

## Service Methods

### DateWiseAttendanceService
Located at: `src/main/java/com/medhir/Attendance/service/newmodel/DateWiseAttendanceService.java`

Key methods:
- `createOrUpdateAttendance()` - Create or update attendance for a specific date and employee
- `getAttendanceByDate()` - Get attendance for a specific date
- `getEmployeeAttendance()` - Get attendance for a specific employee on a specific date
- `updateEmployeeCheckIn()` - Update employee check-in
- `updateEmployeeCheckOut()` - Update employee check-out
- `updateManualAttendance()` - Manual attendance update
- `updateRegularizationAttendance()` - Regularization attendance update
- `getMonthlyAttendanceStats()` - Get monthly attendance statistics

## Repository Methods

### DateWiseAttendanceRepository
Located at: `src/main/java/com/medhir/Attendance/repository/newmodel/DateWiseAttendanceRepository.java`

Key methods:
- `findByYearAndMonthAndDay()` - Find by specific date
- `findByYearAndMonth()` - Find by year and month
- `findByYear()` - Find by year
- `findByEmployeeAttendanceContainingKey()` - Find by employee ID

## Usage Examples

### 1. Manual Attendance Update
```java
// Update manual attendance for employee TES105
DateWiseAttendance attendance = attendanceService.updateManualAttendance(
    2025, 8, 3,           // year, month, day
    "TES105",             // employeeId
    "HR001",              // updatedBy
    8.0,                  // hours
    false,                // isHoliday
    true                  // leaveUtilized
);
```

### 2. Check-in Update
```java
// Update check-in for employee TES105
DateWiseAttendance attendance = attendanceService.updateEmployeeCheckIn(
    2025, 8, 3,           // year, month, day
    "TES105",             // employeeId
    "TES105",             // updatedBy
    LocalDateTime.now()    // checkInTime
);
```

### 3. Get Daily Attendance
```java
// Get attendance for a specific date
Optional<DateWiseAttendance> attendance = attendanceService.getAttendanceByDate(2025, 8, 3);
```

## Benefits of New Model

1. **Efficient Daily Queries**: Easy to get all employees' attendance for a specific day
2. **Activity Tracking**: Complete audit trail of all attendance changes
3. **Flexible Structure**: Supports different types of attendance updates
4. **Scalable**: Can handle multiple employees per day efficiently
5. **Audit Trail**: Each change is tracked with who made it and when

## Migration Strategy

The new model is implemented in parallel with the existing model:
- New code is in `newmodel` package
- Old code remains unchanged
- Can be tested independently
- Easy to switch over when ready

## Testing

Test file: `src/test/java/com/medhir/Attendance/newmodel/DateWiseAttendanceTest.java`

Run tests to verify the model structure and functionality. 