package com.medhir.rest.dto.sales;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PendingActivityDTO {
    private String id;
    private String title;
    private String dueDate;
    private String type;
}