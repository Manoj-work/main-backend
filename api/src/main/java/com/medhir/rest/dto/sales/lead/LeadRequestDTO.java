package com.medhir.rest.dto.sales.lead;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LeadRequestDTO {
    private String companyId;
    private String name;
    private String propertyName;
    @Pattern(regexp = "^[0-9]{10}$", message = "Contact number must be 10 digits")
    private String contactNumber;
    
    @Email(message = "Invalid email format")
    private String email;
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



    private String propertyType;

    private String address;
    private float area;
    private String budget;
    private String designStyle;
    private String leadSource;
    private String notes;
    private String stageId; // Changed from status to stageId for better data integrity
    private String priority; // Added: Priority as string (Low, Medium, High)
    private String salesRep;
    private String designer;
    private String callDescription;
    private List<String> callHistory = new ArrayList<>();

    @Pattern(
            regexp = "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}$",
            message = "Next call must be in yyyy-MM-dd'T'HH:mm:ss format"
    )
    private String nextCall;

    private float finalQuotation;
    private float signupAmount;

    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Payment date must be in yyyy-MM-dd format")
    private String paymentDate;

    private String paymentMode;
    private String panNumber;
    private float discount;
    private String reasonForLost;
    private String reasonForJunk;
    private String submittedBy;
    private String paymentDetailsFileName;
    private String bookingFormFileName;
    private float initialQuote;
    private String completionTimeline;
    private String requirements;
    private String dateOfLost;
    private String dateOfJunk;
    private String assignedSalesRep;  // Optional field for assignment
    private String assignedDesigner;  // Optional field for assignment
    private String dateOfCreation; // Added: Date of creation (ISO date string)
    @Pattern(
            regexp = "^$|^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[0-9A-Z]{1}[Z]{1}[0-9A-Z]{1}$",
            message = "Invalid GST format. Must be a 15-character alphanumeric GSTIN or empty.")
    private String gst;
}