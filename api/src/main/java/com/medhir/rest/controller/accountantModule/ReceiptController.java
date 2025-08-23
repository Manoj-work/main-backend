package com.medhir.rest.controller.accountantModule;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medhir.rest.dto.accountantModule.receipt.ReceiptCreateDTO;
import com.medhir.rest.dto.accountantModule.receipt.ReceiptResponse;
import com.medhir.rest.dto.accountantModule.receipt.UnallocatedReceiptsResponse;
import com.medhir.rest.model.accountantModule.Receipt;
import com.medhir.rest.model.accountantModule.VendorModel;
import com.medhir.rest.service.accountantModule.ReceiptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/receipts")
@RequiredArgsConstructor
public class ReceiptController {

    private final ReceiptService receiptService;

    /**
     * Create Receipt - companyId will come from query param
     */
//    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
//    public ResponseEntity<?> createReceipt(
//            @RequestPart("receipt") String receiptJson,  // Expects JSON string for ReceiptCreateDTO
//            @RequestPart(value = "file", required = false) MultipartFile file,
//
//            throws JsonProcessingException {
//
//        ObjectMapper mapper = new ObjectMapper();
//        ReceiptCreateDTO request = mapper.readValue(receiptJson, ReceiptCreateDTO.class);
//
//        // Ensure companyId from query param is set in DTO
//        request.setCompanyId(companyId);
//
//        Receipt savedReceipt = receiptService.createReceipt(request, file);
//
//        return ResponseEntity.ok(Map.of("message", "Receipt created successfully!"));
//    }
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createReceipt(
            @RequestPart("receipt") String receiptJson,  // JSON string for ReceiptCreateDTO
            @RequestPart(value = "file", required = false) MultipartFile file
    ) throws JsonProcessingException {

        // Convert JSON string into DTO
        ObjectMapper mapper = new ObjectMapper();
        ReceiptCreateDTO request = mapper.readValue(receiptJson, ReceiptCreateDTO.class);

        // Optional: validate required fields (similar to Invoice controller)
        if (request.getCompanyId() == null || request.getCompanyId().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Company ID is required. Please provide companyId in the request."
            ));
        }

        // Call service
        Receipt savedReceipt = receiptService.createReceipt(request, file);

        return ResponseEntity.ok(Map.of(
                "message", "Receipt created successfully!"
        ));
    }


    /**
     * Get receipt by receipt number - filtered by companyId
     */
    @GetMapping("/receiptNumber")
    public ResponseEntity<ReceiptResponse> getReceiptByNumber(
            @RequestParam String receiptNumber,
            @RequestParam String companyId) {

        return ResponseEntity.ok(receiptService.getReceiptByNumber(receiptNumber, companyId));
    }

    /**
     * Get all receipts for a company
     */
    @GetMapping
    public ResponseEntity<List<ReceiptResponse>> getAllReceipts(
            @RequestParam String companyId) {

        return ResponseEntity.ok(receiptService.getAllReceipts(companyId));
    }

    /**
     * Get receipts for a specific project within a company
     */
    @GetMapping("/project/{projectId}")
    public ResponseEntity<List<ReceiptResponse>> getReceiptsByProject(
            @PathVariable String projectId,
            @RequestParam String companyId) {

        return ResponseEntity.ok(receiptService.getReceiptsByProjectId(projectId, companyId));
    }

    @GetMapping("/unallocated/project/{projectId}")
    public ResponseEntity<UnallocatedReceiptsResponse> getUnallocatedReceipts(
            @PathVariable String projectId,
            @RequestParam String companyId) {

        return ResponseEntity.ok(receiptService.getUnallocatedReceipts(projectId, companyId));
    }

    @GetMapping("/company/{companyId}")
    public ResponseEntity<List<Receipt>> geReceiptByCompanyId(@PathVariable String companyId) {
        return ResponseEntity.ok(receiptService.getReceiptsByCompanyId(companyId));
    }
}
