package com.medhir.Attendance.util;

import com.medhir.Attendance.dto.newmodel.EmployeeAttendanceResponse;
import com.medhir.Attendance.model.newmodel.DateWiseAttendance;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class EmployeeAttendanceMapper {

    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Convert DateWiseAttendance.EmployeeAttendance to EmployeeAttendanceResponse
     */
    public static EmployeeAttendanceResponse toResponse(DateWiseAttendance.EmployeeAttendance attendance) {
        if (attendance == null) {
            return null;
        }

        EmployeeAttendanceResponse response = new EmployeeAttendanceResponse();
        
        // Format first checkin
        response.setFirstCheckIn(formatEpochToDate(attendance.getFirstCheckIn()));
        
        // Format last checkout
        response.setLastCheckOut(formatEpochToDate(attendance.getLastCheckOut()));
        
        // Copy other fields
        response.setWorkingHours(attendance.getWorkingHours());
        response.setHoliday(attendance.isHoliday());
        response.setLeaveUtilized(attendance.getLeaveUtilized());
        
        // Convert activities
        if (attendance.getActivity() != null) {
            List<EmployeeAttendanceResponse.ActivityResponse> activityResponses = 
                attendance.getActivity().stream()
                    .map(EmployeeAttendanceMapper::toActivityResponse)
                    .collect(Collectors.toList());
            response.setActivity(activityResponses);
        }

        return response;
    }

    /**
     * Convert DateWiseAttendance.Activity to EmployeeAttendanceResponse.ActivityResponse
     */
    private static EmployeeAttendanceResponse.ActivityResponse toActivityResponse(DateWiseAttendance.Activity activity) {
        if (activity == null) {
            return null;
        }

        EmployeeAttendanceResponse.ActivityResponse response = new EmployeeAttendanceResponse.ActivityResponse();
        response.setUpdatedBy(activity.getUpdatedBy());
        response.setUpdatedAt(formatEpochToDate(activity.getUpdatedAt()));
        response.setType(activity.getType());
        response.setHours(activity.getHours());

        return response;
    }

    /**
     * Format epoch seconds to readable date string
     */
    private static String formatEpochToDate(Long epochSeconds) {
        if (epochSeconds == null) {
            return null;
        }

        try {
            return EpochUtil.fromEpochSeconds(epochSeconds, ZONE_ID)
                .format(DATE_FORMATTER);
        } catch (Exception e) {
            // Return null if formatting fails
            return null;
        }
    }
} 