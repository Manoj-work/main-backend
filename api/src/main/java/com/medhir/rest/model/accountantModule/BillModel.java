package com.medhir.rest.model.accountantModule;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

 
import java.util.List;

@Document(collection = "bills")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class BillModel {

        @Id
        @JsonIgnore
        private String id;

    @Indexed(unique = true)
    private String billId;

    // Company Info
    @NotBlank(message = "Company ID is required")
    private String companyId;

    @NotBlank(message = "Vendor ID is required")
    private String vendorId;

    // Vendor Details
    @NotBlank(message = "GSTIN is required")
    private String gstin;

    @NotBlank(message = "Vendor Address is required")
    private String vendorAddress;

    private Double tdsPercentage;

    // private String gstTreatment;

    // private boolean reverseCharge;

    // Bill Details
    @NotBlank(message = "Bill number is required")
    private String billNumber;

    @NotBlank(message = "Bill reference (invoice number) is required")
    private String billReference;

    @NotBlank(message = "Bill date is required")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private String billDate;


    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private String dueDate;

    // @NotBlank(message = "Place of supply is required")
    // private String placeOfSupply;

    // private String journal;

    // private String currency;

    @Builder.Default
    private Status status = Status.DRAFT;

    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.UN_PAID;

    @Valid
    @NotEmpty(message = "At least one bill line item is required")
    private List<BillLineItem> billLineItems;

    @NotNull(message = "Total before GST is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Total before GST cannot be negative")
    private Float totalBeforeGST;

    @NotNull(message = "Total GST is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Total GST cannot be negative")
    private Float totalGST;

    private Float tdsApplied;

    @NotNull(message = "Final amount is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Final amount cannot be negative")
    private Float finalAmount;
    private String placeOfSupply; // "Interstate" or "Intrastate"
    private Float cgst;
    private Float sgst;
    private Float igst;


    @Builder.Default
    @DecimalMin(value = "0.0", inclusive = true, message = "Total paid cannot be negative")
    private Float totalPaid = 0f;

    // Support for multiple payments
    private List<BillPayment> billPayments;

    // Keep single paymentId for backward compatibility (will be the latest payment ID)
    // private String paymentId;

    // Other Info
    // private String paymentTerms;
    // private String recipientBank;
    // private String ewayBillNumber;
    // private String transporter;
    // private String vehicleNumber;
    // private String vendorReference;
    // private String shippingAddress;
    // private String billingAddress;
    // private String internalNotes;

    private List<String> attachmentUrls;

    // Line Items Inner Class with Validation
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BillLineItem {

        @NotBlank(message = "Product or service name is required")
        private String productOrService;

        private String description;

        @NotBlank(message = "HSN or SAC code is required")
        private String hsnOrSac;

        @Min(value = 1, message = "Quantity must be at least 1")
        private int quantity;

        @NotBlank(message = "Unit of Measure is required")
        private String uom;

        @NotNull(message = "Rate is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Rate must be greater than 0")
        private Float rate;

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.0", inclusive = true, message = "Amount cannot be negative")
        private Float amount;

        @NotNull(message = "GST percent is required")
        @DecimalMin(value = "0.0", inclusive = true, message = "GST percent cannot be negative")
        private Float gstPercent;

        @NotNull(message = "GST amount is required")
        @DecimalMin(value = "0.0", inclusive = true, message = "GST amount cannot be negative")
        private Float gstAmount;

        @NotNull(message = "Total amount is required")
        @DecimalMin(value = "0.0", inclusive = true, message = "Total amount cannot be negative")
        private Float totalAmount;
    }

    // Bill Payment Inner Class
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BillPayment {
        private String paymentId;
        private Float paidAmount;
        private String paymentDate;
        private String notes;
    }

    public Float getDueAmount() {
        if (finalAmount == null || totalPaid == null) return null;
        return finalAmount - totalPaid;
    }

    public static enum PaymentStatus {
        PAID,
        UN_PAID,
        PARTIALLY_PAID
    }

    public static enum Status {
        DRAFT,
        POSTED
    }
}
