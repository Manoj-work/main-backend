package com.medhir.rest.dto.sales.lead;

import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LeadConversionResponseDTO {
    private String leadId;
    private String leadName;
    private String oldStatus;
    private String newStatus;

    private Float signupAmount;
    private String paymentDate;
    private String paymentMode;
    private String panNumber;
    private Float discount;


    private String conversionNoteId;
    private String conversionNoteContent;
    private String convertedBy;
    private String conversionTimestamp;
    private String message;
    private String requirements;
    @Pattern(
            regexp = "^$|^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[0-9A-Z]{1}[Z]{1}[0-9A-Z]{1}$",
            message = "Invalid GST format. Must be a 15-character alphanumeric GSTIN or empty.")
    private String gst;
} 