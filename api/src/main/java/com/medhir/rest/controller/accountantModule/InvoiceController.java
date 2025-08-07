package com.medhir.rest.controller.accountantModule;

import com.medhir.rest.dto.accountantModule.invoice.InvoiceCreateDTO;
import com.medhir.rest.dto.accountantModule.invoice.InvoiceResponse;
import com.medhir.rest.model.accountantModule.Invoice;
import com.medhir.rest.service.accountantModule.InvoiceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    @PostMapping
    public ResponseEntity<?> createInvoice(@Valid @RequestBody InvoiceCreateDTO request) {
        // If companyId is not provided, try to derive it from user context
        if (request.getCompanyId() == null || request.getCompanyId().trim().isEmpty()) {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() != null) {
                // You can extract companyId from user details or JWT token
                // For now, we'll throw an error asking for companyId
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Company ID is required. Please provide companyId in the request body."
                ));
            }
        }
        
        Invoice createdInvoice = invoiceService.createInvoice(request);

        return ResponseEntity.ok(Map.of(
                "message", "Invoice created successfully!"
//                "invoice", createdInvoice
        ));
    }

    @GetMapping
    public List<InvoiceResponse> getAllInvoices() {
        return invoiceService.getAllInvoices();
    }

    @GetMapping("/{invoiceNumber}")
    public ResponseEntity<InvoiceResponse> getInvoiceById(@PathVariable String invoiceNumber) {
        InvoiceResponse invoiceResponse = invoiceService.getInvoiceByNumber(invoiceNumber);
        return ResponseEntity.ok(invoiceResponse);
    }

    @GetMapping("/project/{projectId}")
    public ResponseEntity<List<InvoiceResponse>> getInvoicesByProjectId(@PathVariable String projectId){
        List<InvoiceResponse> invoices  = invoiceService.getInvoicesByProjectId(projectId);
        return ResponseEntity.ok(invoices);
    }

    /**
     * Get the next auto-generated invoice number for a company
     * This endpoint can be used by frontend to pre-populate the invoice number field
     */
    @GetMapping("/next-number/company/{companyId}")
    public ResponseEntity<Map<String, String>> getNextInvoiceNumber(@PathVariable String companyId) {
        try {
            String nextNumber = invoiceService.getNextInvoiceNumber(companyId);
            return ResponseEntity.ok(Map.of("nextInvoiceNumber", nextNumber));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

}
