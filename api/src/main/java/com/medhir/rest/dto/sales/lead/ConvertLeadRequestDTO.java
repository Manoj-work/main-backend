package com.medhir.rest.dto.sales.lead;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConvertLeadRequestDTO {
    


    
    @NotBlank(message = "Sign-up Amount is required")
    private float signupAmount;
    
    @NotBlank(message = "Payment Date is required")
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Payment Date must be in yyyy-MM-dd format")
    private String paymentDate;
    
    @NotBlank(message = "Payment Mode is required")
    private String paymentMode;
    
    @NotBlank(message = "PAN Number is required")
    @Pattern(regexp = "^[A-Z]{5}[0-9]{4}[A-Z]{1}$", message = "PAN Number must be in valid format (e.g., ABCDE1234F)")
    private String panNumber;
    
    private float discount;
    @Pattern(
            regexp = "^$|^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[0-9A-Z]{1}[Z]{1}[0-9A-Z]{1}$",
            message = "Invalid GST format. Must be a 15-character alphanumeric GSTIN or empty.")
    private String gst;

    private String paymentDetailsFileName;
    private String bookingFormFileName;
    
    @NotBlank(message = "Conversion Notes are required")
    private String conversionNotes;
} 