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
@Document(collection = "receipts")
public class Receipt {

    @JsonIgnore
    @Id
    private String id;

    @Indexed(unique = true)
    private String receiptNumber;  // Unique number

    @Indexed
    private String projectId;      // Link to lead
    private String customerId;     // Link to Customer
    @Indexed
    private String companyId;

    private String receiptDate;    // ISO String or LocalDate

    private Float amountReceived;
    private String receiptFileUrl;

    private String paymentMethod;
    private String bankAccountId;
    private String paymentTransactionId;
    private Float allocatedAmount;

//    private List<String>attachmentUrls;

    @Builder.Default
    private List<LinkedInvoice> linkedInvoices = new ArrayList<>();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LinkedInvoice {
        private String invoiceNumber;
        private Float amountAllocated;
    }

//    public Float getUnallocatedAmount() {
//        if (amountReceived == null) return 0f;
//        if (allocatedAmount == null) return amountReceived;
//        return amountReceived - allocatedAmount;
//    }

    public double getUnallocatedAmount() {
        if (amountReceived == 0) return 0;
        return amountReceived - allocatedAmount;
    }

}
