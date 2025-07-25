package com.medhir.Attendance.service;

import com.medhir.Attendance.dto.ManualBulkCheckinRequest;
import com.medhir.Attendance.dto.MonthlyAttendanceSummaryDTO;
import com.medhir.Attendance.model.*;
import com.medhir.Attendance.exception.CustomException;
import com.medhir.Attendance.repository.DailyAttendanceRepository;
import com.medhir.Attendance.repository.DepartmentRepository;
import com.medhir.Attendance.repository.EmployeeRepository;
import com.medhir.Attendance.repository.LeaveRepository;
import com.medhir.Attendance.util.EpochUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AttendanceSummaryService {

    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Kolkata");

    @Autowired
    private DailyAttendanceRepository dailyAttendanceRepository;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private LeaveRepository leaveRepository;
    @Autowired
    private DailyAttendanceRepository dailyRepo;
    @Autowired
    private DepartmentRepository departmentRepository;


    public MonthlyAttendanceSummaryDTO getMonthlySummary(String employeeId, int year, int month) {
        // 0. Check if employee exists
        Optional<Employee> empOpt = employeeRepository.findByEmployeeId(employeeId);
        if (empOpt.isEmpty()) {
            throw new CustomException("Employee not found", HttpStatus.NOT_FOUND);
        }

        Optional<DepartmentModel> departmentModel = departmentRepository.findByDepartmentId(empOpt.get().getDepartment());


        Employee employee = empOpt.get();
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate today = LocalDate.now();
        LocalDate end = LocalDate.of(year, month, start.lengthOfMonth());
        if (today.isBefore(end)) {
            end = today;
        }

        // 1. Get present dates
        List<LocalDate> presentDates = getPresentDates(employeeId, start, end);

        // 2. Get leave and comp-off dates
        LeaveDatesSummary leaveSummary = getLeaveDates(employeeId, start, end, year, month);

        // 3. Weekly offs
        List<String> weeklyOffs = new ArrayList<>();
        if(departmentModel.isPresent()){
            weeklyOffs = departmentModel.get().getWeeklyHolidays();
        }
        List<LocalDate> weeklyOffDates = calculateWeeklyOffDates(weeklyOffs, start, end);

        // 4. All days in range
        List<LocalDate> allDates = getAllDatesInRange(start, end);

        // 5. Absent dates = all - present - leave - weekly offs
        Set<LocalDate> excluded = new HashSet<>();
        excluded.addAll(presentDates);
        excluded.addAll(leaveSummary.fullLeaveDates);
        excluded.addAll(leaveSummary.halfDayLeaveDates);
        excluded.addAll(leaveSummary.fullCompoffDates);
        excluded.addAll(leaveSummary.halfCompoffDates);
        excluded.addAll(weeklyOffDates);

        List<LocalDate> absentDates = allDates.stream()
                .filter(d -> !excluded.contains(d))
                .collect(Collectors.toList());

        // 6. Build and return DTO
        MonthlyAttendanceSummaryDTO dto = new MonthlyAttendanceSummaryDTO();
        dto.setPresentDates(presentDates);
        dto.setFullLeaveDates(leaveSummary.fullLeaveDates);
        dto.setHalfDayLeaveDates(leaveSummary.halfDayLeaveDates);
        dto.setFullCompoffDates(leaveSummary.fullCompoffDates);
        dto.setHalfCompoffDates(leaveSummary.halfCompoffDates);
        dto.setWeeklyOffDates(weeklyOffDates);
        dto.setAbsentDates(absentDates);

        return dto;
    }

    private List<LocalDate> getPresentDates(String employeeId, LocalDate start, LocalDate end) {
        long startEpoch = EpochUtil.toEpochSeconds(start, ZONE_ID);
        long endEpoch = EpochUtil.toEpochSeconds(end.plusDays(1), ZONE_ID) - 1;

        List<DailyAttendance> records = dailyAttendanceRepository
                .findByEmployeeIdAndDateEpochInclusive(employeeId, startEpoch, endEpoch);

        return records.stream()
                .filter(d -> d.getLogs() != null && !d.getLogs().isEmpty())
                .map(d -> EpochUtil.fromEpochSecondsToDate(d.getDateEpoch(), ZONE_ID))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private LeaveDatesSummary getLeaveDates(String employeeId, LocalDate start, LocalDate end, int year, int month) {
        List<LeaveModel> leaves = leaveRepository.findByEmployeeIdAndStatusAndLeaveDatesBetween(employeeId, "Approved", start, end);
        LeaveDatesSummary summary = new LeaveDatesSummary();
        for (LeaveModel leave : leaves) {
            for (LocalDate date : leave.getLeaveDates()) {
                if (date.getYear() == year && date.getMonthValue() == month) {
                    if ("Leave".equalsIgnoreCase(leave.getLeaveName())) {
                        if ("FULL_DAY".equalsIgnoreCase(leave.getShiftType())) summary.fullLeaveDates.add(date);
                        else summary.halfDayLeaveDates.add(date);
                    } else if ("Comp-Off".equalsIgnoreCase(leave.getLeaveName()) || "Comp Off".equalsIgnoreCase(leave.getLeaveName())) {
                        if ("FULL_DAY".equalsIgnoreCase(leave.getShiftType())) summary.fullCompoffDates.add(date);
                        else summary.halfCompoffDates.add(date);
                    }
                }
            }
        }
        return summary;
    }

    private List<LocalDate> calculateWeeklyOffDates(List<String> weeklyOffs, LocalDate start, LocalDate end) {
        List<LocalDate> result = new ArrayList<>();
        Set<String> upperWeeklyOffs = weeklyOffs.stream().map(String::toUpperCase).collect(Collectors.toSet());
        LocalDate date = start;
        while (!date.isAfter(end)) {
            if (upperWeeklyOffs.contains(date.getDayOfWeek().name())) {
                result.add(date);
            }
            date = date.plusDays(1);
        }
        return result;
    }

    private List<LocalDate> getAllDatesInRange(LocalDate start, LocalDate end) {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate date = start;
        while (!date.isAfter(end)) {
            dates.add(date);
            date = date.plusDays(1);
        }
        return dates;
    }

    private static class LeaveDatesSummary {
        List<LocalDate> fullLeaveDates = new ArrayList<>();
        List<LocalDate> halfDayLeaveDates = new ArrayList<>();
        List<LocalDate> fullCompoffDates = new ArrayList<>();
        List<LocalDate> halfCompoffDates = new ArrayList<>();
    }

    public  Map<String, Object> manualBulkCheckin(ManualBulkCheckinRequest request) {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        List<String> employeeIds = request.getEmployeeIds();
        List<String> presentDates = request.getPresentDates();
        List<String> absentDates = request.getAbsentDates();
        // Check all employeeIds exist in EmployeeRepository
        List<Employee> foundEmployees = employeeRepository.findByEmployeeIdIn(employeeIds);
        List<String> foundEmpIds = foundEmployees.stream().map(Employee::getEmployeeId).toList();
        List<String> notFound = new ArrayList<>();
        for (String empId : employeeIds) {
            if (!foundEmpIds.contains(empId)) {
                notFound.add(empId);
            }
        }
        if (!notFound.isEmpty()) {
            throw new CustomException("Employee(s) not found: " + notFound, HttpStatus.NOT_FOUND);
        }
        int totalPresent = 0;
        int totalAbsent = 0;
        for (Employee employee : foundEmployees) {
            String empId = employee.getEmployeeId();
            String empName = employee.getName();
            // Handle present dates
            for (String dateStr : presentDates) {
                LocalDate date = LocalDate.parse(dateStr);
                long dayEpoch = EpochUtil.toEpochSeconds(date.atStartOfDay(), zone);
                long checkinEpoch = EpochUtil.toEpochSeconds(date.atTime(9, 0), zone);
                long checkoutEpoch = EpochUtil.toEpochSeconds(date.atTime(18, 0), zone);
                DailyAttendance daily = dailyRepo.findByEmployeeIdAndDateEpoch(empId, dayEpoch)
                        .orElse(new DailyAttendance(null, empId, dayEpoch, new ArrayList<>()));
                List<CheckInOut> logs = daily.getLogs();
                boolean alreadyMarked = logs.stream().anyMatch(log -> "checkin".equalsIgnoreCase(log.getType()));
                if (alreadyMarked) continue;
                logs.add(new CheckInOut("checkin", checkinEpoch, null));
                logs.add(new CheckInOut("checkout", checkoutEpoch, null));
                daily.setLogs(logs);
                dailyRepo.save(daily);
//                updateSummaryOnCheckIn(empId, date);
                totalPresent++;
            }
            // Handle absent dates
            for (String dateStr : absentDates) {
                LocalDate date = LocalDate.parse(dateStr);
                long dayEpoch = EpochUtil.toEpochSeconds(date.atStartOfDay(), zone);
                Optional<DailyAttendance> dailyOpt = dailyRepo.findByEmployeeIdAndDateEpoch(empId, dayEpoch);
                if (dailyOpt.isPresent()) {
                    dailyRepo.delete(dailyOpt.get());
                    totalAbsent++;
                }
            }
        }
        return Map.of(
                "status", true,
                "message", "Marked present for " + totalPresent + " entries and deleted " + totalAbsent + " absent entries."
        );
    }
}
