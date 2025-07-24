package com.medhir.rest.model.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "employee_auth")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeAuth  {
    @Id
    private String id;

    @Indexed(unique = true)
    private String employeeId;

    private String password;

} 