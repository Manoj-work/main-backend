package com.medhir.rest.dto.sales;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KanbanLeadDTO {
    private String leadId;
    private String companyId;
    private String ProjectId;
    private String name;
    private String salesRep;
    private String designer;
    private String salesRepName;
    private String designerName;
    private String priority;
    private String propertyType;
    private String dateOfCreation;
    private String budget;
    private Boolean isFreeze;
    private String address;
    private String contactNumber;
    private String email;
    private String paymentDate;
    private String dateOfLost;
    private String dateOfJunk;
    private float finalQuotation;
    private float signupAmount;
    private List<PendingActivityDTO> pendingActivities= new ArrayList<>();
}