package com.medhir.rest.model.attendance;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Map;

@Document(collection = "employee_attendance_summary")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeAttendanceSummary {

    @Id
    @JsonIgnore
    private String id; // e.g. "summary_emp002"
    private String employeeId;

    private Map<String, YearAttendance> years; // key: year (e.g. "2025")

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @AllArgsConstructor
    public static class YearAttendance {
        private Map<String, MonthAttendance> months; // key: month (e.g. "4" for April)
    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @AllArgsConstructor
    public static class MonthAttendance {
        private Map<String, DayAttendanceMeta> days; // key: date (e.g. "10")
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DayAttendanceMeta {
        private String statusCode; // e.g. "PR", "AB", etc.
        private String leaveId; // ID of the leave if status is "Leave"

        public DayAttendanceMeta(String statusCode) {
            this.statusCode = statusCode;
        }
    }

    public enum AttendanceStatus {
        PRESENT("PR", "Present"),
        PRESENT_WITH_LEAVE("PL", "Approved Leave"),
        PRESENT_ON_HOLIDAY("PH", "Present on Holiday"),
        HALF_DAY("HD", "Half Day"),
        HALF_DAY_ON_HOLIDAY("HH", "Half Day on Holiday"),
        ABSENT("AB", "Absent"),
        LOSS_OF_PAY("LOP", "Loss of Pay"),
        HOLIDAY("HO", "Holiday"),
        PRESENT_HALF_DAY_ON_LOP("HLOP", "Present Half Day on Loss of Pay");

        private final String code;
        private final String label;

        AttendanceStatus(String code, String label) {
            this.code = code;
            this.label = label;
        }

        public String getCode() { return code; }
        public String getLabel() { return label; }

        public static AttendanceStatus fromCode(String code) {
            for (AttendanceStatus s : values()) {
                if (s.code.equalsIgnoreCase(code)) return s;
            }
            throw new IllegalArgumentException("Invalid attendance status code: " + code);
        }
    }
}
