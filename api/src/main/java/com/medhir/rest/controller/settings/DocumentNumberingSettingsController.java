package com.medhir.rest.controller.settings;

import com.medhir.rest.model.settings.DocumentNumberingSettingsModel;
import com.medhir.rest.service.settings.DocumentNumberingSettingsService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/settings/account")
public class DocumentNumberingSettingsController {

    @Autowired
    private DocumentNumberingSettingsService documentNumberingSettingsService;

    @GetMapping("/company/{companyId}")
    public ResponseEntity<DocumentNumberingSettingsModel> getDocumentNumberingSettingsByCompany(@PathVariable String companyId) {
        return ResponseEntity.ok(documentNumberingSettingsService.getDocumentNumberingSettingsByCompany(companyId));
    }

    @PostMapping("/company/{companyId}")
    public ResponseEntity<DocumentNumberingSettingsModel> createDocumentNumberingSettings(
            @PathVariable String companyId,
            @Valid @RequestBody DocumentNumberingSettingsModel settings) {
        settings.setCompanyId(companyId);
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

    // Document numbering specific endpoints
    @PostMapping("/document-numbering/company/{companyId}/generate-invoice-number")
    public ResponseEntity<Map<String, String>> generateNextInvoiceNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.generateNextInvoiceNumber(companyId);
        return ResponseEntity.ok(Map.of("nextInvoiceNumber", nextNumber));
    }

    @PostMapping("/document-numbering/company/{companyId}/generate-purchase-order-number")
    public ResponseEntity<Map<String, String>> generateNextPurchaseOrderNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.generateNextPurchaseOrderNumber(companyId);
        return ResponseEntity.ok(Map.of("nextPurchaseOrderNumber", nextNumber));
    }

    @PostMapping("/document-numbering/company/{companyId}/generate-receipt-number")
    public ResponseEntity<Map<String, String>> generateNextReceiptNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.generateNextReceiptNumber(companyId);
        return ResponseEntity.ok(Map.of("nextReceiptNumber", nextNumber));
    }

    // Preview endpoints (without incrementing)
    @GetMapping("/document-numbering/company/{companyId}/preview-invoice-number")
    public ResponseEntity<Map<String, String>> previewNextInvoiceNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.previewNextInvoiceNumber(companyId);
        return ResponseEntity.ok(Map.of("nextInvoiceNumber", nextNumber));
    }

    @GetMapping("/document-numbering/company/{companyId}/preview-purchase-order-number")
    public ResponseEntity<Map<String, String>> previewNextPurchaseOrderNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.previewNextPurchaseOrderNumber(companyId);
        return ResponseEntity.ok(Map.of("nextPurchaseOrderNumber", nextNumber));
    }

    @GetMapping("/document-numbering/company/{companyId}/preview-receipt-number")
    public ResponseEntity<Map<String, String>> previewNextReceiptNumber(@PathVariable String companyId) {
        String nextNumber = documentNumberingSettingsService.previewNextReceiptNumber(companyId);
        return ResponseEntity.ok(Map.of("nextReceiptNumber", nextNumber));
    }

    // Test endpoint to create default settings
    @PostMapping("/document-numbering/company/{companyId}/create-default")
    public ResponseEntity<DocumentNumberingSettingsModel> createDefaultSettings(
            @PathVariable String companyId,
            @RequestBody(required = false) DocumentNumberingSettingsModel customDefaults) {
        
        return ResponseEntity.ok(documentNumberingSettingsService.createDefaultDocumentNumberingSettings(companyId, customDefaults));
    }
} 