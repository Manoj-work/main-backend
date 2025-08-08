package com.medhir.rest.dto.accountantModule.receipt;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReceiptCreateDTO {

    @NotBlank
    private String projectId;

    @NotBlank
    private String customerId;

    @NotBlank
    private String companyId;

    // Receipt number is optional - will be auto-generated if not provided
    private String receiptNumber;

    @NotBlank
    private String receiptDate;

    @NotNull
    @DecimalMin(value = "0.0", inclusive = false)
    private Float amountReceived;

    private String paymentMethod;
    private String bankAccountId;
    private String paymentTransactionId;
//    private List<String> attachmentUrls;
    private String receiptFileUrl;
    @Builder.Default
    private List<LinkedInvoiceDTO> linkedInvoices = List.of();  // Optional at creation

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LinkedInvoiceDTO {
        @NotBlank
        private String invoiceNumber;  // Link by invoice number

        @NotNull
        @DecimalMin(value = "0.0", inclusive = false)
        private Float amountAllocated;
    }
}
