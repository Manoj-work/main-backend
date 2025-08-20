package com.medhir.rest.model.settings;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "document_numbering_settings")
public class DocumentNumberingSettingsModel {

    @Id
    @JsonIgnore
    private String id;

    @NotBlank(message = "Company ID cannot be empty")
    private String companyId;
    private List<String> vendorTag = new ArrayList<>();
    private String settingsId;

    // Invoice Numbering Settings
    @NotBlank(message = "Invoice prefix cannot be empty")
    private String invoicePrefix;

    @NotNull(message = "Invoice starting number cannot be null")
    @Min(value = 1, message = "Invoice starting number must be at least 1")
    private Integer invoiceStartingNumber;

    @NotNull(message = "Invoice current number cannot be null")
    @Min(value = 1, message = "Invoice current number must be at least 1")
    private Integer invoiceCurrentNumber;

    // Purchase Order Numbering Settings
    @NotBlank(message = "Purchase Order prefix cannot be empty")
    private String purchaseOrderPrefix;

    @NotNull(message = "Purchase Order starting number cannot be null")
    @Min(value = 1, message = "Purchase Order starting number must be at least 1")
    private Integer purchaseOrderStartingNumber;

    @NotNull(message = "Purchase Order current number cannot be null")
    @Min(value = 1, message = "Purchase Order current number must be at least 1")
    private Integer purchaseOrderCurrentNumber;

    // Receipt Numbering Settings
    @NotBlank(message = "Receipt prefix cannot be empty")
    private String receiptPrefix;

    @NotNull(message = "Receipt starting number cannot be null")
    @Min(value = 1, message = "Receipt starting number must be at least 1")
    private Integer receiptStartingNumber;

    @NotNull(message = "Receipt current number cannot be null")
    @Min(value = 1, message = "Receipt current number must be at least 1")
    private Integer receiptCurrentNumber;

    private String createdAt;
    private String updatedAt;

    // Helper methods to get next numbers
    public String getNextInvoiceNumber() {
        return invoicePrefix + String.format("%04d", invoiceCurrentNumber);
    }

    public String getNextPurchaseOrderNumber() {
        return purchaseOrderPrefix + String.format("%04d", purchaseOrderCurrentNumber);
    }

    public String getNextReceiptNumber() {
        return receiptPrefix + String.format("%04d", receiptCurrentNumber);
    }

    // Helper methods to increment numbers
    public void incrementInvoiceNumber() {
        this.invoiceCurrentNumber++;
    }

    public void incrementPurchaseOrderNumber() {
        this.purchaseOrderCurrentNumber++;
    }

    public void incrementReceiptNumber() {
        this.receiptCurrentNumber++;
    }
} 