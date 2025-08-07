package com.medhir.rest.dto.sales.lead;

import com.medhir.rest.dto.sales.activity.ActivityDTO;
import com.medhir.rest.dto.sales.activity.ActivityLogDTO;
import com.medhir.rest.dto.sales.activity.NoteDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LeadResponseDTO {
    private String companyId;
    private String leadId;
    private String name;
    private String contactNumber;
    private String email;
    private String projectType;

    private String address;
    private Float area;
    private String alternateContactNumber;
    private String referralName;
    private String firstMeetingDate;
    private String firstCallDate;
    private String freezingAmountProof;
    private Float freezingAmount;
    private String freezingPaymentDate;
    private String freezingPaymentMode;
    private Boolean isFreeze;
    private String designTimeline;
    private String floorPlan;
    private String projectName;

    private Float budget;
    private String designStyle;
    private String leadSource;
    private String notes;
    private String stageId;
    private String stageName;
    private String stageColor;
    private String priority;
    private String salesRep;
    private String salesRepName;
    private String designer;
    private String designerName;
    private String submittedBy;
    private String submittedByName;
    private Float quotedAmount;
    private Float finalQuotation;
    private Float signupAmount;
    private String paymentDate;
    private String paymentMode;
    private String panNumber;
    private Float discount;
    private String reasonForLost;
    private String reasonForJunk;
    private String paymentDetailsFileName;
    private String bookingFormFileName;
    private Float initialQuote;
    private String completionTimeline;
    private String requirements;
    private String assignedSalesRep;
    private String assignedDesigner;
    private String createdAt;
    private String updatedAt;
    private String dateOfCreation;
    private List<ActivityDTO> activities;
    private List<NoteDTO> notesList;
    private List<ActivityLogDTO> activityLogs;
} 