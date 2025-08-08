package com.medhir.rest.dto.accountantModule.invoice;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InvoiceCreateDTO {

    @NotBlank(message = "ProjectId is required")
    private String projectId;

    @NotBlank(message = "Customer Id is required")
    private String customerId;

    // Company ID is optional - can be derived from context or user session
    private String companyId;

    // Invoice number is optional - will be auto-generated if not provided
    private String invoiceNumber;

    @NotBlank(message = "Invoice date is required")
    private String invoiceDate; // String is fine if you're parsing elsewhere

    @NotBlank(message = "Due date is required")
    private String dueDate;

    @NotEmpty(message = "At least one invoice item is required")
    private List<InvoiceItemDTO> items;

    @NotNull(message = "Subtotal is required")
    private Float subtotal;

    @NotNull(message = "Total GST is required")
    private Float totalGst;

    @NotNull(message = "Total amount is required")
    private Float totalAmount;

    private String projectType;
    private Float cgst;
    private Float sgst;
    private Float igst;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class InvoiceItemDTO {
        @NotBlank(message = "Item name is required")
        private String itemName;

        private String description;

        private String hsnOrSac;

        @Min(value = 1, message = "Quantity must be at least 1")
        private int quantity;

        @NotBlank(message = "UOM is required")
        private String uom;

        @DecimalMin(value = "0.0", inclusive = false, message = "Rate must be greater than 0")
        private Float rate;

        @DecimalMin(value = "0.0", message = "GST % cannot be negative")
        private Float gstPercentage;

        private Float total; // line total provided by frontend
    }

    private List<LinkedReceiptDTO> linkedReceipts;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LinkedReceiptDTO {
        private String receiptNumber;
        private Float amountAllocated;
    }

}
