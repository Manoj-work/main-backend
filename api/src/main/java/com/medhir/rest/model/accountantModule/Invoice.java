package com.medhir.rest.model.accountantModule;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "invoices")
public class Invoice {

    @JsonIgnore
    @Id
    private String id;

    @Indexed(unique = true)
    private String invoiceNumber;

    @Indexed
    private String projectId;      // Reference to the Project
    private String customerId;     // Reference to the Customer

    private String invoiceDate;
    private String dueDate;
    private String projectType;
    private Float cgst;
    private Float sgst;
    private Float igst;

    private List<InvoiceItem> items;

    private Float subtotal;
    private Float totalGst;
    private Float totalAmount;
    private Float amountReceived;
    @Builder.Default
    private Status status = Status.PENDING;
    @Builder.Default
    private List<LinkedReceipt> linkedReceipts = new ArrayList<>();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LinkedReceipt {
        private String receiptNumber;
        private Float amountAllocated;
    }

//    public Float getAmountRemaining() {
//        // If amountReceived is null → treat it as ZERO
//        Float received = amountReceived == 0F ? 0F : amountReceived;
//        return totalAmount - received;
//    }

    public Float getAmountRemaining() {
        // amountReceived and totalAmount are Float wrappers, can be null
        float received = amountReceived != null ? amountReceived : 0f;
        float total = totalAmount != null ? totalAmount : 0f;
        return total - received;
    }





    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class InvoiceItem {
        private String itemName;     // Product or Service
        private String description;
        private String hsnOrSac;     // HSN/SAC code
        private int quantity;
        private String uom;          // Unit of Measure
        private double rate;
        private double gstPercentage;
        private double total;        // Total for this line item
    }
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class InvoiceType{
        private boolean project;
        private boolean nonProject;
    }

    public static enum Status {
        PENDING, PAID,PARTIALLYPAID
    }

}