package com.medhir.rest.dto.accountantModule.invoice;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceResponse {

    private String invoiceId;

    private ProjectInfo project;

    private CustomerInfo customer;

    private String invoiceNumber;
    private Float cgst;
    private Float sgst;
    private Float igst;
    private String invoiceDate;
    private String dueDate;

    private Float subtotal;
    private Float totalGst;
    private Float totalAmount;
    private Float amountReceived;
    private Float amountRemaining;

    private List<InvoiceItem> items;

    private String status;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProjectInfo {
        private String projectId;
        private String projectName;
        private String address;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerInfo {
        private String customerId;
        private String customerName;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InvoiceItem {
        private String itemName;
        private String description;
        private String hsnOrSac;
        private int quantity;
        private String uom;
        private Float rate;
        private Float gstPercentage;
        private Float total;
    }
    private List<LinkedReceiptInfo> linkedReceipts;
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LinkedReceiptInfo {
        private String receiptNumber;
        private Float amountAllocated;
    }
}
