package com.medhir.rest.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

@Getter
@Setter
@Document(collection = "arrears")
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Arrears {

    @Id
    @JsonIgnore
    private String id;

    @NotBlank(message = "Employee ID cannot be empty")
    @Indexed
    private String employeeId;

    @NotBlank(message = "Company ID cannot be empty")
    @Indexed
    private String companyId;

    @NotNull(message = "Month is required")
    @Min(value = 1, message = "Month must be between 1 and 12")
    @Max(value = 12, message = "Month must be between 1 and 12")
    @Indexed
    private Integer month;

    @NotNull(message = "Year is required")
    @Indexed
    private Integer year;

    @Min(value = 0, message = "Arrears paid cannot be negative")
    private Float arrearsPaid = 0.0f;

    @Min(value = 0, message = "Arrears deducted cannot be negative")
    private Float arrearsDeducted = 0.0f;

    @Indexed(unique = true)
    private String arrearsId;

    public String getArrearsId() {
        return employeeId + "_" + companyId + "_" + month + "_" + year;
    }
}
