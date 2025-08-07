package com.medhir.rest.controller.settings;

import com.medhir.rest.model.settings.DocumentNumberingSettingsModel;
import com.medhir.rest.service.settings.DocumentNumberingSettingsService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/document-numbering-settings")
public class DocumentNumberingSettingsController {

    @Autowired
    private DocumentNumberingSettingsService documentNumberingSettingsService;

    @GetMapping("/company/{companyId}")
    public ResponseEntity<DocumentNumberingSettingsModel> getDocumentNumberingSettingsByCompany(@PathVariable String companyId) {
        return ResponseEntity.ok(documentNumberingSettingsService.getDocumentNumberingSettingsByCompany(companyId));
    }

    @PostMapping
    public ResponseEntity<DocumentNumberingSettingsModel> createDocumentNumberingSettings(
            @Valid @RequestBody DocumentNumberingSettingsModel settings) {
        return ResponseEntity.ok(documentNumberingSettingsService.createDocumentNumberingSettings(settings));
    }

    @PutMapping("/company/{companyId}")
    public ResponseEntity<DocumentNumberingSettingsModel> updateDocumentNumberingSettings(
            @PathVariable String companyId,
            @Valid @RequestBody DocumentNumberingSettingsModel settings) {
        return ResponseEntity.ok(documentNumberingSettingsService.updateDocumentNumberingSettings(companyId, settings));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteDocumentNumberingSettings(@PathVariable String id) {
        documentNumberingSettingsService.deleteDocumentNumberingSettings(id);
        return ResponseEntity.ok(Map.of("message", "Document numbering settings deleted successfully"));
    }

    // Number generation endpoints
    @PostMapping("/company/{companyId}/generate-invoice-number")
    public ResponseEntity<Map<String, String>> generateNextInvoiceNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.generateNextInvoiceNumber(companyId);
        return ResponseEntity.ok(Map.of("nextInvoiceNumber", nextNumber));
    }

    @PostMapping("/company/{companyId}/generate-purchase-order-number")
    public ResponseEntity<Map<String, String>> generateNextPurchaseOrderNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.generateNextPurchaseOrderNumber(companyId);
        return ResponseEntity.ok(Map.of("nextPurchaseOrderNumber", nextNumber));
    }

    @PostMapping("/company/{companyId}/generate-receipt-number")
    public ResponseEntity<Map<String, String>> generateNextReceiptNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.generateNextReceiptNumber(companyId);
        return ResponseEntity.ok(Map.of("nextReceiptNumber", nextNumber));
    }

    // Preview endpoints (without incrementing)
    @GetMapping("/company/{companyId}/preview-invoice-number")
    public ResponseEntity<Map<String, String>> previewNextInvoiceNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.previewNextInvoiceNumber(companyId);
        return ResponseEntity.ok(Map.of("nextInvoiceNumber", nextNumber));
    }

    @GetMapping("/company/{companyId}/preview-purchase-order-number")
    public ResponseEntity<Map<String, String>> previewNextPurchaseOrderNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.previewNextPurchaseOrderNumber(companyId);
        return ResponseEntity.ok(Map.of("nextPurchaseOrderNumber", nextNumber));
    }

    @GetMapping("/company/{companyId}/preview-receipt-number")
    public ResponseEntity<Map<String, String>> previewNextReceiptNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.previewNextReceiptNumber(companyId);
        return ResponseEntity.ok(Map.of("nextReceiptNumber", nextNumber));
    }

    // Test endpoint to create default settings
    @PostMapping("/company/{companyId}/create-default")
    public ResponseEntity<DocumentNumberingSettingsModel> createDefaultSettings(@PathVariable String companyId) {
        DocumentNumberingSettingsModel defaultSettings = DocumentNumberingSettingsModel.builder()
                .companyId(companyId)
                .invoicePrefix("INV-")
                .invoiceStartingNumber(1001)
                .invoiceCurrentNumber(1001)
                .purchaseOrderPrefix("PO-")
                .purchaseOrderStartingNumber(1001)
                .purchaseOrderCurrentNumber(1001)
                .receiptPrefix("RCPT-")
                .receiptStartingNumber(1001)
                .receiptCurrentNumber(1001)
                .build();
        
        return ResponseEntity.ok(documentNumberingSettingsService.createDocumentNumberingSettings(defaultSettings));
    }
} 