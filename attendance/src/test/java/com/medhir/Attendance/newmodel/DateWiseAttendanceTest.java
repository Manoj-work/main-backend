package com.medhir.Attendance.newmodel;

import com.medhir.Attendance.model.newmodel.DateWiseAttendance;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DateWiseAttendanceTest {

    @Test
    public void testDateWiseAttendanceCreation() {
        // Test ID generation
        String id = DateWiseAttendance.generateId(2025, 8, 3);
        assertEquals("attendance_2025_08_03", id);
        
        // Test with single digit month and day
        String id2 = DateWiseAttendance.generateId(2025, 3, 5);
        assertEquals("attendance_2025_03_05", id2);
    }

    @Test
    public void testEmployeeAttendanceCreation() {
        // Create employee attendance
        DateWiseAttendance.EmployeeAttendance employeeAttendance = new DateWiseAttendance.EmployeeAttendance();
        employeeAttendance.setFirstCheckIn(1733222400L); // 2025-08-03 09:00:00 UTC
        employeeAttendance.setLastCheckOut(1733251200L); // 2025-08-03 17:00:00 UTC
        employeeAttendance.setWorkingHours(8.0f);
        employeeAttendance.setHoliday(false);
        employeeAttendance.setLeaveUtilized(0.0f);
        
        // Create activity
        DateWiseAttendance.Activity activity = new DateWiseAttendance.Activity();
        activity.setUpdatedBy("TES105");
        activity.setUpdatedAt(1733226000L); // 2025-08-03 10:00:00 UTC
        activity.setType("manual");
        activity.setHours(0.0f);
        
        List<DateWiseAttendance.Activity> activities = new ArrayList<>();
        activities.add(activity);
        employeeAttendance.setActivity(activities);
        
        // Verify the data
        assertEquals(1733222400L, employeeAttendance.getFirstCheckIn());
        assertEquals(1733251200L, employeeAttendance.getLastCheckOut());
        assertEquals(8.0f, employeeAttendance.getWorkingHours());
        assertFalse(employeeAttendance.isHoliday());
        assertEquals(0.0f, employeeAttendance.getLeaveUtilized());
        assertEquals(1, employeeAttendance.getActivity().size());
        assertEquals("TES105", employeeAttendance.getActivity().get(0).getUpdatedBy());
    }

    @Test
    public void testDateWiseAttendanceModel() {
        // Create the main model
        String id = DateWiseAttendance.generateId(2025, 8, 3);
        Map<String, DateWiseAttendance.EmployeeAttendance> employeeAttendanceMap = new HashMap<>();
        
        // Create employee attendance for TES105
        DateWiseAttendance.EmployeeAttendance tes105Attendance = new DateWiseAttendance.EmployeeAttendance();
        tes105Attendance.setFirstCheckIn(null);
        tes105Attendance.setLastCheckOut(null);
        tes105Attendance.setWorkingHours(0.0f);
        tes105Attendance.setHoliday(false);
        tes105Attendance.setLeaveUtilized(1.0f);
        
        DateWiseAttendance.Activity tes105Activity = new DateWiseAttendance.Activity();
        tes105Activity.setUpdatedBy("TES105");
        tes105Activity.setUpdatedAt(1733226000L); // 2025-08-03 10:00:00 UTC
        tes105Activity.setType("manual");
        tes105Activity.setHours(0.0f);
        
        List<DateWiseAttendance.Activity> tes105Activities = new ArrayList<>();
        tes105Activities.add(tes105Activity);
        tes105Attendance.setActivity(tes105Activities);
        
        // Create employee attendance for TES106
        DateWiseAttendance.EmployeeAttendance tes106Attendance = new DateWiseAttendance.EmployeeAttendance();
        tes106Attendance.setFirstCheckIn(null);
        tes106Attendance.setLastCheckOut(null);
        tes106Attendance.setWorkingHours(0.0f);
        tes106Attendance.setHoliday(true);
        tes106Attendance.setLeaveUtilized(0.0f);
        
        DateWiseAttendance.Activity tes106Activity = new DateWiseAttendance.Activity();
        tes106Activity.setUpdatedBy("HR001");
        tes106Activity.setUpdatedAt(1733222400L); // 2025-08-03 08:00:00 UTC
        tes106Activity.setType("regularization");
        tes106Activity.setHours(0.0f);
        
        List<DateWiseAttendance.Activity> tes106Activities = new ArrayList<>();
        tes106Activities.add(tes106Activity);
        tes106Attendance.setActivity(tes106Activities);
        
        // Add to map
        employeeAttendanceMap.put("TES105", tes105Attendance);
        employeeAttendanceMap.put("TES106", tes106Attendance);
        
        // Create the main attendance object
        DateWiseAttendance attendance = new DateWiseAttendance(id, 2025, 8, 3, employeeAttendanceMap);
        
        // Verify the structure matches the expected JSON
        assertEquals("attendance_2025_08_03", attendance.getId());
        assertEquals(2025, attendance.getYear());
        assertEquals(8, attendance.getMonth());
        assertEquals(3, attendance.getDay());
        assertEquals(2, attendance.getEmployeeAttendance().size());
        
        // Verify TES105 data
        DateWiseAttendance.EmployeeAttendance tes105 = attendance.getEmployeeAttendance().get("TES105");
        assertNull(tes105.getFirstCheckIn());
        assertNull(tes105.getLastCheckOut());
        assertEquals(0.0f, tes105.getWorkingHours());
        assertFalse(tes105.isHoliday());
        assertEquals(1.0f, tes105.getLeaveUtilized());
        assertEquals("TES105", tes105.getActivity().get(0).getUpdatedBy());
        assertEquals("manual", tes105.getActivity().get(0).getType());
        
        // Verify TES106 data
        DateWiseAttendance.EmployeeAttendance tes106 = attendance.getEmployeeAttendance().get("TES106");
        assertNull(tes106.getFirstCheckIn());
        assertNull(tes106.getLastCheckOut());
        assertEquals(0.0f, tes106.getWorkingHours());
        assertTrue(tes106.isHoliday());
        assertEquals(0.0f, tes106.getLeaveUtilized());
        assertEquals("HR001", tes106.getActivity().get(0).getUpdatedBy());
        assertEquals("regularization", tes106.getActivity().get(0).getType());
    }
} 