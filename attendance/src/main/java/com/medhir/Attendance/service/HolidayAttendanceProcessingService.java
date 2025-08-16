package com.medhir.Attendance.service;

import com.medhir.Attendance.model.DateWiseAttendance;
import com.medhir.Attendance.model.Employee;
import com.medhir.Attendance.model.DepartmentModel;
import com.medhir.Attendance.model.PublicHolidayModel;
import com.medhir.Attendance.repository.EmployeeRepository;
import com.medhir.Attendance.repository.DepartmentRepository;
import com.medhir.Attendance.repository.PublicHolidayRepository;
import com.medhir.Attendance.repository.DateWiseAttendanceRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@Slf4j
public class HolidayAttendanceProcessingService {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private PublicHolidayRepository publicHolidayRepository;

    @Autowired
    private DateWiseAttendanceRepository dateWiseAttendanceRepository;

    /**
     * Process holiday attendance for all employees of a company for a given month
     * Creates attendance records only for holiday days
     */
    public HolidayProcessingResult processHolidayAttendance(String companyId, int year, int month) {
        try {
            log.info("Starting holiday attendance processing for company: {}, year: {}, month: {}", 
                    companyId, year, month);

            // Get all employees for the company
            List<Employee> companyEmployees = employeeRepository.findByCompanyId(companyId);
            
            if (companyEmployees.isEmpty()) {
                log.warn("No employees found for company: {}", companyId);
                return new HolidayProcessingResult(0, 0, 0, "No employees found for company");
            }

            log.info("Found {} employees for company: {}", companyEmployees.size(), companyId);

            // Get month details
            YearMonth yearMonth = YearMonth.of(year, month);
            int daysInMonth = yearMonth.lengthOfMonth();

            int totalHolidayRecords = 0;
            int totalEmployees = 0;
            int totalErrors = 0;

            // Process each employee
            for (Employee employee : companyEmployees) {
                try {
                    int employeeHolidayRecords = processEmployeeHolidayAttendance(employee, year, month, daysInMonth);
                    totalHolidayRecords += employeeHolidayRecords;
                    totalEmployees++;
                    
                    log.info("Processed holiday attendance for employee: {} - {} holiday records created", 
                            employee.getEmployeeId(), employeeHolidayRecords);
                            
                } catch (Exception e) {
                    totalErrors++;
                    log.error("Error processing holiday attendance for employee: {}: {}", 
                            employee.getEmployeeId(), e.getMessage());
                }
            }

            String message = String.format("Holiday attendance processing completed. " +
                    "Employees: %d, Holiday Records: %d, Errors: %d", 
                    totalEmployees, totalHolidayRecords, totalErrors);

            log.info(message);

            return new HolidayProcessingResult(totalEmployees, totalHolidayRecords, totalErrors, message);

        } catch (Exception e) {
            log.error("Error in holiday attendance processing for company: {}: {}", companyId, e.getMessage());
            return new HolidayProcessingResult(0, 0, 1, "Error: " + e.getMessage());
        }
    }

    /**
     * Process holiday attendance for a specific employee
     */
    private int processEmployeeHolidayAttendance(Employee employee, int year, int month, int daysInMonth) {
        String employeeId = employee.getEmployeeId();
        String departmentId = employee.getDepartment();
        LocalDate joiningDate = employee.getJoiningDate();

        log.info("Processing holiday attendance for employee: {}, department: {}, joining date: {}", 
                employeeId, departmentId, joiningDate);

        int holidayRecordsCreated = 0;

        // Get department weekly holidays
        List<String> weeklyHolidays = getDepartmentWeeklyHolidays(departmentId);

        // Get public holidays for the company
        List<PublicHolidayModel> publicHolidays = publicHolidayRepository.findByCompanyId(employee.getCompanyId());

        // Process each day of the month
        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate currentDate = LocalDate.of(year, month, day);

            // Skip if date is before joining date
            if (joiningDate != null && currentDate.isBefore(joiningDate)) {
                continue;
            }

            // Check if it's a holiday
            boolean isHoliday = checkIfHoliday(currentDate, weeklyHolidays, publicHolidays);

            if (isHoliday) {
                // Create holiday attendance record
                boolean created = createHolidayAttendanceRecord(employeeId, year, month, day, currentDate);
                if (created) {
                    holidayRecordsCreated++;
                    log.debug("Created holiday attendance record for employee: {} on date: {}", 
                            employeeId, currentDate);
                }
            }
        }

        return holidayRecordsCreated;
    }

    /**
     * Get department weekly holidays
     */
    private List<String> getDepartmentWeeklyHolidays(String departmentId) {
        try {
            Optional<DepartmentModel> departmentOpt = departmentRepository.findByDepartmentId(departmentId);
            
            if (departmentOpt.isPresent()) {
                DepartmentModel department = departmentOpt.get();
                List<String> weeklyHolidays = department.getWeeklyHolidays();
                
                if (weeklyHolidays != null && !weeklyHolidays.isEmpty()) {
                    log.debug("Department {} has weekly holidays: {}", departmentId, weeklyHolidays);
                    return weeklyHolidays;
                } else {
                    log.debug("Department {} has no weekly holidays configured", departmentId);
                }
            } else {
                log.warn("Department not found with ID: {}", departmentId);
            }
            
            return List.of();
        } catch (Exception e) {
            log.error("Error getting weekly holidays for department {}: {}", departmentId, e.getMessage());
            return List.of();
        }
    }

    /**
     * Check if the given date is a holiday
     */
    private boolean checkIfHoliday(LocalDate date, List<String> weeklyHolidays, List<PublicHolidayModel> publicHolidays) {
        // Check if it's a weekly holiday
        String dayOfWeek = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        boolean isWeeklyHoliday = weeklyHolidays.contains(dayOfWeek);

        if (isWeeklyHoliday) {
            log.debug("Date {} is a weekly holiday ({})", date, dayOfWeek);
            return true;
        }

        // Check if it's a public holiday
        boolean isPublicHoliday = publicHolidays.stream()
                .anyMatch(holiday -> holiday.getDate().equals(date));

        if (isPublicHoliday) {
            log.debug("Date {} is a public holiday", date);
            return true;
        }

        return false;
    }

    /**
     * Create holiday attendance record
     */
    private boolean createHolidayAttendanceRecord(String employeeId, int year, int month, int day, LocalDate date) {
        try {
            // Check if attendance record already exists for this day
            Optional<DateWiseAttendance> existingAttendanceOpt = 
                dateWiseAttendanceRepository.findByYearAndMonthAndDay(year, month, day);

            DateWiseAttendance dateWiseAttendance;

            if (existingAttendanceOpt.isPresent()) {
                // Use existing attendance record
                dateWiseAttendance = existingAttendanceOpt.get();
                log.debug("Using existing attendance record for date: {}-{}-{}", year, month, day);
            } else {
                // Create new attendance record
                String id = DateWiseAttendance.generateId(year, month, day);
                dateWiseAttendance = new DateWiseAttendance(id, year, month, day, new java.util.HashMap<>());
                log.debug("Created new attendance record for date: {}-{}-{}", year, month, day);
            }

            // Create holiday employee attendance
            DateWiseAttendance.EmployeeAttendance employeeAttendance = new DateWiseAttendance.EmployeeAttendance();
            employeeAttendance.setFirstCheckIn(null);
            employeeAttendance.setLastCheckOut(null);
            employeeAttendance.setWorkingHours(0.0f);
            employeeAttendance.setHoliday(true);
            employeeAttendance.setLeaveUtilized(0.0f);
            employeeAttendance.setActivity(new java.util.ArrayList<>());

            // Add to attendance record
            if (dateWiseAttendance.getEmployeeAttendance() == null) {
                dateWiseAttendance.setEmployeeAttendance(new java.util.HashMap<>());
            }
            dateWiseAttendance.getEmployeeAttendance().put(employeeId, employeeAttendance);

            // Save attendance record
            dateWiseAttendanceRepository.save(dateWiseAttendance);

            log.debug("Created holiday attendance record for employee: {} on date: {}", employeeId, date);
            return true;

        } catch (Exception e) {
            log.error("Error creating holiday attendance record for employee: {} on date: {}: {}", 
                    employeeId, date, e.getMessage());
            return false;
        }
    }

    /**
     * Result class for holiday processing
     */
    public static class HolidayProcessingResult {
        private final int totalEmployees;
        private final int totalHolidayRecords;
        private final int totalErrors;
        private final String message;

        public HolidayProcessingResult(int totalEmployees, int totalHolidayRecords, int totalErrors, String message) {
            this.totalEmployees = totalEmployees;
            this.totalHolidayRecords = totalHolidayRecords;
            this.totalErrors = totalErrors;
            this.message = message;
        }

        public int getTotalEmployees() { return totalEmployees; }
        public int getTotalHolidayRecords() { return totalHolidayRecords; }
        public int getTotalErrors() { return totalErrors; }
        public String getMessage() { return message; }
    }
} 