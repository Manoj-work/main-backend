package com.medhir.Attendance.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "departments")
public class DepartmentModel {
    @Id
    @JsonIgnore
    private String id;

    private String departmentId;
    private String name;
    private List<String> weeklyHolidays = new ArrayList<>();
    private String companyId;
}
