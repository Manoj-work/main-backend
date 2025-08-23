package com.medhir.rest.dto.sales.lead;

import com.medhir.rest.dto.sales.activity.ActivityDTO;
import com.medhir.rest.dto.sales.activity.ActivityLogDTO;
import com.medhir.rest.dto.sales.activity.NoteDTO;
import jakarta.validation.constraints.Pattern;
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
    private String projectId;
    private String name;
    private String contactNumber;
    private String email;
    private String propertyType;

    private String address;
    private float area;
    private String alternateContactNumber;
    private String referralName;
    private String firstMeetingDate;
    private String firstCallDate;
    private String freezingAmountProof;
    private float freezingAmount;
    private String freezingPaymentDate;
    private String freezingPaymentMode;
    private String freezingForm;
    private Boolean isFreeze;
    private String designTimeline;
    private String floorPlan;
    private String propertyName;

    private String budget;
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

    private float finalQuotation;
    private float signupAmount;
    private String paymentDate;
    private String paymentMode;
    private String panNumber;
    private float discount;
    private String reasonForLost;
    private String reasonForJunk;
    private String paymentDetailsFileName;
    private String bookingFormFileName;
    private float initialQuote;
    private String completionTimeline;
    private String requirements;
    private String assignedSalesRep;
    private String assignedDesigner;
    private String createdAt;
    private String updatedAt;
    private String dateOfCreation;
    private String dateOfLost;
    private String dateOfJunk;
    private List<ActivityDTO> activities;
    private List<NoteDTO> notesList;
    private List<ActivityLogDTO> activityLogs;
    @Pattern(
            regexp = "^$|^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[0-9A-Z]{1}[Z]{1}[0-9A-Z]{1}$",
            message = "Invalid GST format. Must be a 15-character alphanumeric GSTIN or empty.")
    private String gst;
} 