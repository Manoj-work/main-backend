package com.medhir.Attendance.dto.newmodel;

import com.medhir.Attendance.model.newmodel.DateWiseAttendance;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DateWiseAttendanceMapper {

    public DateWiseAttendanceResponse toResponse(DateWiseAttendance model) {
        if (model == null) return null;

        DateWiseAttendanceResponse response = new DateWiseAttendanceResponse();
        response.setId(model.getId());
        response.setYear(model.getYear());
        response.setMonth(model.getMonth());
        response.setDay(model.getDay());

        if (model.getEmployeeAttendance() != null) {
            Map<String, DateWiseAttendanceResponse.EmployeeAttendanceResponse> employeeMap = new HashMap<>();
            
            for (Map.Entry<String, DateWiseAttendance.EmployeeAttendance> entry : model.getEmployeeAttendance().entrySet()) {
                String employeeId = entry.getKey();
                DateWiseAttendance.EmployeeAttendance empAttendance = entry.getValue();
                
                DateWiseAttendanceResponse.EmployeeAttendanceResponse empResponse = new DateWiseAttendanceResponse.EmployeeAttendanceResponse();
                empResponse.setFirstCheckIn(DateWiseAttendanceResponse.epochToReadableTimestamp(empAttendance.getFirstCheckIn()));
                empResponse.setLastCheckOut(DateWiseAttendanceResponse.epochToReadableTimestamp(empAttendance.getLastCheckOut()));
                empResponse.setWorkingHours(empAttendance.getWorkingHours());
                empResponse.setHoliday(empAttendance.isHoliday());
                empResponse.setLeaveUtilized(empAttendance.getLeaveUtilized());
                
                if (empAttendance.getActivity() != null) {
                    empResponse.setActivity(empAttendance.getActivity().stream()
                            .map(this::toActivityResponse)
                            .collect(Collectors.toList()));
                }
                
                employeeMap.put(employeeId, empResponse);
            }
            
            response.setEmployeeAttendance(employeeMap);
        }

        return response;
    }

    private DateWiseAttendanceResponse.ActivityResponse toActivityResponse(DateWiseAttendance.Activity activity) {
        if (activity == null) return null;

        DateWiseAttendanceResponse.ActivityResponse response = new DateWiseAttendanceResponse.ActivityResponse();
        response.setUpdatedBy(activity.getUpdatedBy());
        response.setUpdatedAt(DateWiseAttendanceResponse.epochToReadableTimestamp(activity.getUpdatedAt()));
        response.setType(activity.getType());
        response.setHours(activity.getHours());

        return response;
    }
} 