package com.medhir.rest.dto.sales.lead;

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
    private Float finalQuotation;
    private Float signupAmount;
    private String paymentDate;
    private String paymentMode;
    private String panNumber;
    private Float discount;
    private Float initialQuote;
    private String completionTimeline;
    private String conversionNoteId;
    private String conversionNoteContent;
    private String convertedBy;
    private String conversionTimestamp;
    private String message;
    private String requirements;
} 