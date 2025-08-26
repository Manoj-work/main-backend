package com.medhir.rest.controller.accountantModule;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medhir.rest.dto.accountantModule.BillDTO;
import com.medhir.rest.model.accountantModule.BillModel;
import com.medhir.rest.service.accountantModule.BillService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/bills")
public class BillController {

    @Autowired
    private BillService billService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> createBill(
            @RequestPart("bill") String billJson,
            @RequestPart(value = "attachment", required = false) MultipartFile attachment)
            throws JsonProcessingException {

        ObjectMapper mapper = new ObjectMapper();
        BillModel bill = mapper.readValue(billJson, BillModel.class);

        BillModel saved = billService.createBill(bill, attachment);
        return ResponseEntity.ok(Map.of(
                "message", "Bill created successfully"));
    }

    @PutMapping("/{billId}")
    public ResponseEntity<Map<String, Object>> updateBill(
            @PathVariable String billId,
            @RequestPart("bill") @Valid String billJson,
            @RequestPart(value = "attachment", required = false) MultipartFile attachment)
            throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        BillModel bill = mapper.readValue(billJson, BillModel.class);

        BillModel updated = billService.updateBill(billId, bill, attachment);
        return ResponseEntity.ok(Map.of(
                "message", "Bill updated successfully"
        // "bill", updated
        ));
    }

    @GetMapping
    public ResponseEntity<List<BillDTO>> getAllBills(
            @RequestParam(value = "companyId", required = false) String companyId,
            @RequestParam(value = "vendorId", required = false) String vendorId) {
        
        // If both companyId and vendorId are provided, filter by both
        if (companyId != null && vendorId != null) {
            List<BillDTO> bills = billService.getBillDTOsByCompanyIdAndVendorId(companyId, vendorId);
            return ResponseEntity.ok(bills);
        }
        
        // If only companyId is provided, filter by company
        if (companyId != null) {
            List<BillDTO> bills = billService.getBillDTOsByCompanyId(companyId);
            return ResponseEntity.ok(bills);
        }
        
        // If no parameters provided, return all bills
        return ResponseEntity.ok(billService.getAllBillDTOs());
    }

    @GetMapping("/{billId}")
    public ResponseEntity<BillDTO> getBillById(@PathVariable String billId) {
        return ResponseEntity.ok(billService.getBillDTOById(billId));
    }

    @GetMapping("/company/{companyId}")
    public ResponseEntity<List<BillDTO>> getBillsByCompanyId(@PathVariable String companyId) {
        return ResponseEntity.ok(billService.getBillDTOsByCompanyId(companyId));
    }

    @GetMapping("/vendor/{vendorId}")
    public ResponseEntity<List<BillDTO>> getBillsByVendorId(@PathVariable String vendorId) {
        return ResponseEntity.ok(billService.getBillDTOsByVendorId(vendorId));
    }

    /**
     * Get bills by company ID and vendor ID
     * Example: GET /bills?companyId=123&vendorId=456
     * @deprecated Use GET /bills?companyId=123&vendorId=456 instead
     */
    @GetMapping("/filter")
    @Deprecated
    public ResponseEntity<List<BillDTO>> getBillsByCompanyIdAndVendorId(
            @RequestParam String companyId,
            @RequestParam String vendorId) {
        List<BillDTO> bills = billService.getBillDTOsByCompanyIdAndVendorId(companyId, vendorId);
        return ResponseEntity.ok(bills);
    }

    @GetMapping("/{billId}/payment-history")
    public ResponseEntity<List<BillDTO.BillPaymentDTO>> getBillPaymentHistory(@PathVariable String billId) {
        return ResponseEntity.ok(billService.getBillPaymentHistory(billId));
    }

    @GetMapping("/status/{paymentStatus}")
    public ResponseEntity<List<BillDTO>> getBillsByPaymentStatus(@PathVariable String paymentStatus) {
        BillModel.PaymentStatus status;
        try {
            status = BillModel.PaymentStatus.valueOf(paymentStatus.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(billService.getBillsByPaymentStatus(status));
    }
}