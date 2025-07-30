package com.medhir.Attendance.service;

import com.medhir.Attendance.model.DepartmentModel;
import com.medhir.Attendance.model.Employee;
import com.medhir.Attendance.model.EmployeeAttendanceSummary;
import com.medhir.Attendance.model.LeaveBalance;
import com.medhir.Attendance.model.PublicHolidayModel;
import com.medhir.Attendance.repository.DepartmentRepository;
import com.medhir.Attendance.repository.EmployeeAttendanceSummaryRepository;
import com.medhir.Attendance.repository.EmployeeRepository;
import com.medhir.Attendance.repository.LeaveBalanceRepository;
import com.medhir.Attendance.repository.PublicHolidayRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;

@Service
@Slf4j
public class EmployeeAttendanceSummaryService {

    @Autowired
    private EmployeeAttendanceSummaryRepository summaryRepository;

    @Autowired
    private LeaveBalanceRepository leaveBalanceRepository;
    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private PublicHolidayRepository publicHolidayRepository;


    public void updateAttendanceSummary(String employeeId, Map<String, String> dateStatusMap) {
        String summaryId = "summary_" + employeeId;
        EmployeeAttendanceSummary summary = summaryRepository.findById(summaryId).orElse(
                new EmployeeAttendanceSummary(summaryId, employeeId, new HashMap<>())
        );
        for (Map.Entry<String, String> entry : dateStatusMap.entrySet()) {
            String dateStr = entry.getKey(); // yyyy-MM-dd
            String statusCode = entry.getValue();
            // Validate status code
            EmployeeAttendanceSummary.AttendanceStatus.fromCode(statusCode); // throws if invalid
            LocalDate date = LocalDate.parse(dateStr);
            String year = String.valueOf(date.getYear());
            String month = String.valueOf(date.getMonthValue());
            String day = String.valueOf(date.getDayOfMonth());

            summary.getYears().putIfAbsent(year, new EmployeeAttendanceSummary.YearAttendance(new HashMap<>()));
            EmployeeAttendanceSummary.YearAttendance yearAttendance = summary.getYears().get(year);
            yearAttendance.getMonths().putIfAbsent(month, new EmployeeAttendanceSummary.MonthAttendance(new HashMap<>()));
            EmployeeAttendanceSummary.MonthAttendance monthAttendance = yearAttendance.getMonths().get(month);
            monthAttendance.getDays().put(day, new EmployeeAttendanceSummary.DayAttendanceMeta(statusCode));
        }
        summaryRepository.save(summary);
    }

    public EmployeeAttendanceSummary getAttendanceSummary(String employeeId) {
        String summaryId = "summary_" + employeeId;
        return summaryRepository.findById(summaryId).orElse(null);
    }

    public Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> getMonthlyAttendance(String employeeId, String year, String month) {
        String summaryId = "summary_" + employeeId;
        EmployeeAttendanceSummary summary = summaryRepository.findById(summaryId).orElse(null);
        if (summary == null) return null;
        EmployeeAttendanceSummary.YearAttendance yearAttendance = summary.getYears().get(year);
        if (yearAttendance == null) return null;
        EmployeeAttendanceSummary.MonthAttendance monthAttendance = yearAttendance.getMonths().get(month);
        if (monthAttendance == null) return null;
        return monthAttendance.getDays();
    }

    public List<EmployeeAttendanceSummary> getAttendanceSummariesForEmployees(List<String> employeeIds) {
        return summaryRepository.findByEmployeeIdIn(employeeIds);
    }

    public Map<String, Integer> getStatusCounts(EmployeeAttendanceSummary summary, String year, String month) {
        Map<String, Integer> counts = new HashMap<>();
        if (summary == null || summary.getYears() == null) return counts;
        for (EmployeeAttendanceSummary.YearAttendance yearAtt : summary.getYears().values()) {
            if (yearAtt == null || yearAtt.getMonths() == null) continue;
            for (EmployeeAttendanceSummary.MonthAttendance monthAtt : yearAtt.getMonths().values()) {
                if (monthAtt == null || monthAtt.getDays() == null) continue;
                for (EmployeeAttendanceSummary.DayAttendanceMeta day : monthAtt.getDays().values()) {
                    if (day == null || day.getStatusCode() == null) continue;
                    counts.put(day.getStatusCode(), counts.getOrDefault(day.getStatusCode(), 0) + 1);
                }
            }
        }
        // Add LOP from negative leave balance for the month
        if (summary != null && summary.getEmployeeId() != null && year != null && month != null) {
            LeaveBalance leaveBalance = leaveBalanceRepository.findByEmployeeIdAndMonthAndYear(summary.getEmployeeId(), month, Integer.parseInt(year)).orElse(null);
            if (leaveBalance != null) {
                double totalAvailable = leaveBalance.getTotalAvailableBalance();
                log.info("Leave balance for empId={}, month={}, year={}: {}", summary.getEmployeeId(), month, year, totalAvailable);
                if (totalAvailable < 0) {
                    int negativeDays = (int)Math.ceil(Math.abs(totalAvailable));
                    log.info("Adding {} to LOP count due to negative leave balance", negativeDays);
                    counts.put("LOP", counts.getOrDefault("LOP", 0) + negativeDays);
                }
            } else {
                log.info("No leave balance found for empId={}, month={}, year={}", summary.getEmployeeId(), month, year);
            }
        }
        log.info("Final LOP count for empId={}, month={}, year={}: {}", summary != null ? summary.getEmployeeId() : null, month, year, counts.getOrDefault("LOP", 0));
        return counts;
    }

    public Map<String, Object> getMonthlyAttendanceSummary(String employeeId, String year, String month) {
        log.info("Fetching monthly attendance for employeeId={}, year={}, month={}", employeeId, year, month);

        Employee employee = employeeRepository.findByEmployeeId(employeeId).orElse(null);
        Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days = getMonthlyAttendance(employeeId, year, month);
        if (days == null) {
            days = new HashMap<>();
            log.info("No existing attendance records found for employeeId={}, creating empty map", employeeId);
        }

        List<String> weeklyOffDays = new ArrayList<>();
        if (employee != null && employee.getDepartment() != null) {
            Optional<DepartmentModel> deptOpt = departmentRepository.findByDepartmentId(employee.getDepartment());
            if (deptOpt.isPresent()) {
                DepartmentModel dept = deptOpt.get();
                if (dept.getWeeklyHolidays() != null) {
                    weeklyOffDays = dept.getWeeklyHolidays();
                }
            }
        }

        addWeeklyOffsToDays(employee, year, month, days);
        addPublicHolidaysToDays(employee, year, month, days);
        log.info("Days after adding weekly offs and public holidays: {}", days.size());

        Map<String, Double> statusCounts = new HashMap<>();
        for (EmployeeAttendanceSummary.DayAttendanceMeta meta : days.values()) {
            if (meta != null && meta.getStatusCode() != null) {
                statusCounts.put(meta.getStatusCode(), statusCounts.getOrDefault(meta.getStatusCode(), 0.0) + 1.0);
            }
        }
        log.info("Status counts before leave balance adjustment: {}", statusCounts);

        int numericMonth = Integer.parseInt(month);
        LeaveBalance leaveBalance = leaveBalanceRepository.findByEmployeeIdAndNumericMonthAndYear(
                employeeId, numericMonth, Integer.parseInt(year)).orElse(null);

        if (leaveBalance != null) {
            double totalAvailable = leaveBalance.getTotalAvailableBalance();
            log.info("Leave balance found for employeeId={}, month={}, year={}: totalAvailable={}",
                    employeeId, month, year, totalAvailable);

            if (totalAvailable < 0) {
                double negativeDays = Math.abs(totalAvailable);
                double currentLOP = statusCounts.getOrDefault("LOP", 0.0);
                double newLOP = currentLOP + negativeDays;
                statusCounts.put("LOP", newLOP);
                log.info("Adding negative leave balance: currentLOP={}, negativeDays={}, newLOP={}",
                        currentLOP, negativeDays, newLOP);
            } else {
                log.info("Leave balance is not negative: {}", totalAvailable);
            }
        } else {
            log.info("No leave balance found for employeeId={}, numericMonth={}, year={}",
                    employeeId, numericMonth, year);
        }

        // Get public holidays for the month
        List<PublicHolidayModel> publicHolidays = new ArrayList<>();
        if (employee != null && employee.getCompanyId() != null) {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate firstDay = LocalDate.of(y, m, 1);
            LocalDate lastDay = firstDay.withDayOfMonth(firstDay.lengthOfMonth());
            publicHolidays = publicHolidayRepository.findByCompanyIdAndDateBetween(
                    employee.getCompanyId(), firstDay, lastDay);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("days", days);
        response.put("statusCounts", statusCounts);
        response.put("weeklyOffDays", weeklyOffDays);
        response.put("publicHolidays", publicHolidays);

        return response;
    }

    public Map<String, Object> getCompanyMonthlyAttendance(String companyId, String year, String month) {
        List<Employee> employees = employeeRepository.findByCompanyId(companyId);
        List<String> empIds = new ArrayList<>();
        for (Employee emp : employees) empIds.add(emp.getEmployeeId());

        List<Map<String, Object>> allMonthly = new ArrayList<>();
        for (Employee emp : employees) {
            Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days = getMonthlyAttendance(emp.getEmployeeId(), year, month);
            if (days == null) days = new HashMap<>();

            List<String> weeklyOffDays = new ArrayList<>();
            if (emp.getDepartment() != null) {
                Optional<DepartmentModel> deptOpt = departmentRepository.findByDepartmentId(emp.getDepartment());
                if (deptOpt.isPresent()) {
                    DepartmentModel dept = deptOpt.get();
                    if (dept.getWeeklyHolidays() != null) {
                        weeklyOffDays = dept.getWeeklyHolidays();
                    }
                }
            }

            addWeeklyOffsToDays(emp, year, month, days);
            addPublicHolidaysToDays(emp, year, month, days);

            Map<String, Object> empAttendance = new HashMap<>();
            empAttendance.put("employeeId", emp.getEmployeeId());
            empAttendance.put("paidDays",0);
            empAttendance.put("days", days);
            empAttendance.put("weeklyOffDays", weeklyOffDays);
            allMonthly.add(empAttendance);
        }

        // Get public holidays for the company
        List<PublicHolidayModel> publicHolidays = new ArrayList<>();
        if (!employees.isEmpty() && employees.get(0).getCompanyId() != null) {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate firstDay = LocalDate.of(y, m, 1);
            LocalDate lastDay = firstDay.withDayOfMonth(firstDay.lengthOfMonth());
            publicHolidays = publicHolidayRepository.findByCompanyIdAndDateBetween(
                    employees.get(0).getCompanyId(), firstDay, lastDay);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("monthlyAttendance", allMonthly);
        response.put("publicHolidays", publicHolidays);
        return response;
    }

    public Map<String, Object> getManagerTeamMonthlyAttendance(String managerId, String year, String month) {
        Optional<Employee> managerOpt = employeeRepository.findByEmployeeId(managerId);
        if (!managerOpt.isPresent()) return null;

        Employee manager = managerOpt.get();
        List<String> teamIds = manager.getAssignTo();
        if (teamIds == null) teamIds = new ArrayList<>();
        if (!teamIds.contains(managerId)) teamIds.add(managerId); // include manager himself

        List<Map<String, Object>> allMonthly = new ArrayList<>();

        for (String empId : teamIds) {
            Employee emp = employeeRepository.findByEmployeeId(empId).orElse(null);
            Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days =
                    getMonthlyAttendance(empId, year, month);
            if (days == null) days = new HashMap<>();

            List<String> weeklyOffDays = new ArrayList<>();
            if (emp != null && emp.getDepartment() != null) {
                Optional<DepartmentModel> deptOpt = departmentRepository.findByDepartmentId(emp.getDepartment());
                if (deptOpt.isPresent()) {
                    DepartmentModel dept = deptOpt.get();
                    if (dept.getWeeklyHolidays() != null) {
                        weeklyOffDays = dept.getWeeklyHolidays();
                    }
                }
            }

            addWeeklyOffsToDays(emp, year, month, days);
            addPublicHolidaysToDays(emp, year, month, days);

            Map<String, Object> empAttendance = new HashMap<>();
                empAttendance.put("employeeId", empId);
                empAttendance.put("days", days);
                empAttendance.put("weeklyOffDays", weeklyOffDays);
                allMonthly.add(empAttendance);

        }

        // Get public holidays for the manager's company
        List<PublicHolidayModel> publicHolidays = new ArrayList<>();
        if (manager != null && manager.getCompanyId() != null) {
            int y = Integer.parseInt(year);
            int m = Integer.parseInt(month);
            LocalDate firstDay = LocalDate.of(y, m, 1);
            LocalDate lastDay = firstDay.withDayOfMonth(firstDay.lengthOfMonth());
            publicHolidays = publicHolidayRepository.findByCompanyIdAndDateBetween(
                    manager.getCompanyId(), firstDay, lastDay);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("monthlyAttendance", allMonthly);
        response.put("publicHolidays", publicHolidays);
        return response;
    }




    private void addWeeklyOffsToDays(Employee employee, String year, String month, Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days) {
        if (employee == null || employee.getDepartment() == null) return;
        Optional<DepartmentModel> deptOpt = departmentRepository.findByDepartmentId(employee.getDepartment());
        if (!deptOpt.isPresent()) return;
        DepartmentModel dept = deptOpt.get();
        List<String> weeklyHolidays = dept.getWeeklyHolidays();
        if (weeklyHolidays == null || weeklyHolidays.isEmpty()) return;
        int y = Integer.parseInt(year);
        int m = Integer.parseInt(month);
        LocalDate firstDay = LocalDate.of(y, m, 1);
        int lengthOfMonth = firstDay.lengthOfMonth();
        for (int d = 1; d <= lengthOfMonth; d++) {
            LocalDate date = LocalDate.of(y, m, d);
            String dayOfWeekFull = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH); // e.g. "Monday", "Saturday"
            boolean isWeeklyOff = weeklyHolidays.stream().anyMatch(wh -> wh != null && wh.equalsIgnoreCase(dayOfWeekFull));
            if (isWeeklyOff) {
                String dayStr = String.valueOf(d);
                if (!days.containsKey(dayStr) || days.get(dayStr) == null || days.get(dayStr).getStatusCode() == null) {
                    days.put(dayStr, new EmployeeAttendanceSummary.DayAttendanceMeta("H"));
                }
            }
        }
    }

    private void addPublicHolidaysToDays(Employee employee, String year, String month, Map<String, EmployeeAttendanceSummary.DayAttendanceMeta> days) {
        if (employee == null || employee.getCompanyId() == null) return;
        
        int y = Integer.parseInt(year);
        int m = Integer.parseInt(month);
        LocalDate firstDay = LocalDate.of(y, m, 1);
        LocalDate lastDay = firstDay.withDayOfMonth(firstDay.lengthOfMonth());
        
        List<PublicHolidayModel> publicHolidays = publicHolidayRepository.findByCompanyIdAndDateBetween(
                employee.getCompanyId(), firstDay, lastDay);
        
        for (PublicHolidayModel holiday : publicHolidays) {
            LocalDate holidayDate = holiday.getDate();
            if (holidayDate.getYear() == y && holidayDate.getMonthValue() == m) {
                String dayStr = String.valueOf(holidayDate.getDayOfMonth());
                if (!days.containsKey(dayStr) || days.get(dayStr) == null || days.get(dayStr).getStatusCode() == null) {
                    days.put(dayStr, new EmployeeAttendanceSummary.DayAttendanceMeta("H"));
                    log.info("Added public holiday '{}' on day {} for employee {}", 
                            holiday.getHolidayName(), dayStr, employee.getEmployeeId());
                }
            }
        }
    }

} 