package com.medhir.Attendance.dto.newmodel;

public enum AttendanceStatus {
    PRESENT("P", "Present", 8.0f),
    HALF_DAY("P/A", "Half Day", 4.0f),
    ABSENT("A", "Absent", 0.0f);

    private final String code;
    private final String label;
    private final float workingHours;

    AttendanceStatus(String code, String label, float workingHours) {
        this.code = code;
        this.label = label;
        this.workingHours = workingHours;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public float getWorkingHours() {
        return workingHours;
    }

    public static AttendanceStatus fromCode(String code) {
        for (AttendanceStatus status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Invalid attendance status code: " + code);
    }
} 