package com.medhir.rest.dto.accountantModule.receipt;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReceiptResponse {

    private String id;

    private ProjectInfo project;

    private CustomerInfo customer;

    private String receiptNumber;

    private String receiptDate;

    private Float amountReceived;

    private Float allocatedAmount;

    private Float unallocatedAmount;

    private String paymentMethod;

    private String paymentTransactionId;


    private List<LinkedInvoice> linkedInvoices;
//    private List<String> attachmentUrls;
    private String receiptFileUrl;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ProjectInfo {
        private String projectId;
        private String projectName;
        private String address;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class CustomerInfo {
        private String customerId;
        private String customerName;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LinkedInvoice {
        private String invoiceNumber;
        private Float amountAllocated;
    }
}
