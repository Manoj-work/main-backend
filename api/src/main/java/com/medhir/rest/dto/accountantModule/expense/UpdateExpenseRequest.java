package com.medhir.rest.dto.accountantModule.expense;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

 

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateExpenseRequest {
    private String createdBy;
    private String date;
    private String expenseType;
    private String expenseCategory;
    private String projectId;
    private String vendorId;
    private Float amount;
    private String notesDescription;
}
