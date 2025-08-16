package com.medhir.rest.dto.accountantModule;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

 
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillDTO {
    private String billId;
    private String vendorId;
    private String vendorName;
    private String gstin;
    private String vendorAddress;
    private Double tdsPercentage;
    private String billNumber;
    private String billReference;
    private String billDate;
    private String dueDate;
    private String companyId;
    private String companyName;
    private String status;
    private String paymentStatus;
    private List<BillLineItemDTO> billLineItems;
    private Float totalBeforeGST;
    private String placeOfSupply;      // "Interstate" or "Intrastate"
    private Float cgst;           // For intrastate
    private Float sgst;           // For intrastate
    private Float igst;
    private Float totalGST;
    private Float tdsApplied;
    private Float finalAmount;
    private Float totalPaid;
    private List<BillPaymentDTO> billPayments; // Multiple payments for this bill
    private List<String> attachmentUrls;
    private Float dueAmount;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BillLineItemDTO {
        private String productOrService;
        private String description;
        private String hsnOrSac;
        private int quantity;
        private String uom;
        private Float rate;
        private Float amount;
        private Float gstPercent;
        private Float gstAmount;
        private Float totalAmount;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BillPaymentDTO {
        private String paymentId;
        private Float paidAmount;
        private String paymentDate;
    }
} 