package com.medhir.rest.dto.attendance;

import java.util.Map;

public class AttendanceUpdateRequest {
        public String employeeId;
        public Map<String, String> dateStatusMap; // key: yyyy-MM-dd, value: statusCode (e.g. "PR", "AB")
    }