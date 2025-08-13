package com.medhir.rest.controller.accountantModule;

import com.medhir.rest.dto.accountantModule.invoice.InvoiceCreateDTO;
import com.medhir.rest.dto.accountantModule.invoice.InvoiceResponse;
import com.medhir.rest.model.accountantModule.Invoice;
import com.medhir.rest.service.accountantModule.InvoiceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    @PostMapping()
    public ResponseEntity<?> createInvoice(@Valid @RequestBody InvoiceCreateDTO request) {
//        // Validate companyId is provided
//        if (request.getCompanyId() == null || request.getCompanyId().trim().isEmpty()) {
//            return ResponseEntity.badRequest().body(Map.of(
//                "error", "Company ID is required. Please provide companyId in the request body."
//            ));
//        }

        Invoice createdInvoice = invoiceService.createInvoice(request);

        return ResponseEntity.ok(Map.of(
                "message", "Invoice created successfully!"
        ));
    }

    @GetMapping
    public ResponseEntity<List<InvoiceResponse>> getAllInvoices(@RequestParam String companyId) {
        List<InvoiceResponse> invoices = invoiceService.getAllInvoices(companyId);
        return ResponseEntity.ok(invoices);
    }

    @GetMapping("/invoiceNumber")
    public ResponseEntity<InvoiceResponse> getInvoiceById(
            @RequestParam String invoiceNumber,
            @RequestParam String companyId) {
        InvoiceResponse invoiceResponse = invoiceService.getInvoiceByNumber(invoiceNumber, companyId);
        return ResponseEntity.ok(invoiceResponse);
    }

    @GetMapping("/project/{projectId}")
    public ResponseEntity<List<InvoiceResponse>> getInvoicesByProjectId(
            @PathVariable String projectId,
            @RequestParam String companyId) {
        List<InvoiceResponse> invoices = invoiceService.getInvoicesByProjectId(projectId, companyId);
        return ResponseEntity.ok(invoices);
    }

    @GetMapping("/next-number")
    public ResponseEntity<String> getNextInvoiceNumber(@RequestParam String companyId) {
        String nextNumber = invoiceService.getNextInvoiceNumber(companyId);
        return ResponseEntity.ok(nextNumber);
    }


}
