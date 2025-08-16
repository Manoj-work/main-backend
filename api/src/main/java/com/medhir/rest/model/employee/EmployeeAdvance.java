package com.medhir.rest.model.employee;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "employee_advances")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@CompoundIndexes({
    @CompoundIndex(name = "emp_month_year_idx", def = "{'employeeId': 1, 'month': 1, 'year': 1}"),
    @CompoundIndex(name = "month_year_idx", def = "{'month': 1, 'year': 1}"),
    @CompoundIndex(name = "company_month_year_idx", def = "{'companyId': 1, 'month': 1, 'year': 1}")
})
public class EmployeeAdvance {

    @Id
    private String id; // Format: EMP123_2025_08

    private String companyId;
    private String employeeId;
    private int month;
    private int year;

    private float oldAdvance;
    private float thisMonthAdvance;
    private float deductedThisMonth;
    private float balanceForNextMonth;

    /**
     * Generate ID for the document
     */
    public static String generateId(String employeeId, int year, int month) {
        return employeeId + "_" + year + "_" + String.format("%02d", month);
    }
}
