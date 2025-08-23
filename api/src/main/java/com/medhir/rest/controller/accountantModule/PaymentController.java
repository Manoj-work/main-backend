package com.medhir.rest.controller.accountantModule;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medhir.rest.dto.accountantModule.PaymentDTO;
import com.medhir.rest.model.accountantModule.PaymentModel;
import com.medhir.rest.model.accountantModule.VendorModel;
import com.medhir.rest.service.accountantModule.PaymentService;
import com.medhir.rest.service.accountantModule.VendorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private VendorService vendorService;

    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentModel> getPaymentByPaymentId(@PathVariable String paymentId) {
        PaymentModel payment = paymentService.getPaymentByPaymentId(paymentId);
        return ResponseEntity.ok(payment);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createPayment(
            @RequestPart("payment") String paymentJson,
            @RequestPart(value = "paymentProof", required = false) MultipartFile paymentProof) throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        PaymentModel payment = mapper.readValue(paymentJson, PaymentModel.class);
        PaymentModel saved = paymentService.createPayment(payment, paymentProof);
        return ResponseEntity.ok(java.util.Map.of(
            "message", "Payment created successfully",
            "paymentId", saved.getPaymentId()
            // "paymentProofUrl", saved.getPaymentProofUrl()
        ));
    }
    @PutMapping(value = "/{paymentId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> updatePayment(
            @PathVariable String paymentId,
            @RequestPart("payment") String paymentJson,
            @RequestPart(value = "paymentProof", required = false) MultipartFile paymentProof) throws JsonProcessingException {

        ObjectMapper mapper = new ObjectMapper();
        PaymentModel updatedPayment = mapper.readValue(paymentJson, PaymentModel.class);
        updatedPayment.setPaymentId(paymentId); // ensure ID consistency

        PaymentModel result = paymentService.updatePayment(updatedPayment, paymentProof);

        return ResponseEntity.ok(Map.of(
                "message", "Payment updated successfully",
                "paymentId", result.getPaymentId()
        ));
    }

    @GetMapping("/vendor-credit/{vendorId}")
    public ResponseEntity<VendorService.VendorCreditInfo> getVendorCreditInfo(@PathVariable String vendorId) {
        VendorService.VendorCreditInfo creditInfo = vendorService.getVendorCreditInfo(vendorId);
        return ResponseEntity.ok(creditInfo);
    }

    @GetMapping
    public ResponseEntity<List<PaymentDTO>> getAllPayments(
            @RequestParam(value = "companyId", required = false) String companyId,
            @RequestParam(value = "vendorId", required = false) String vendorId) {
        
        // If both companyId and vendorId are provided, filter by both
        if (companyId != null && vendorId != null) {
            List<PaymentDTO> payments = paymentService.getPaymentDTOsByCompanyIdAndVendorId(companyId, vendorId);
            return ResponseEntity.ok(payments);
        }
        
        // If only companyId is provided, filter by company
        if (companyId != null) {
            List<PaymentDTO> payments = paymentService.getPaymentDTOsByCompanyId(companyId);
            return ResponseEntity.ok(payments);
        }
        
        // If no parameters provided, return all payments
        return ResponseEntity.ok(paymentService.getAllPaymentDTOs());
    }
    @GetMapping("/company/{companyId}")
    public ResponseEntity<List<PaymentModel>> getVendorsByCompanyId(@PathVariable String companyId) {
        return ResponseEntity.ok(paymentService.getPaymentByCompanyId(companyId));
    }

    /**
     * Get payments by company ID and vendor ID
     * Example: GET /payments?companyId=123&vendorId=456
     * @deprecated Use GET /payments?companyId=123&vendorId=456 instead
     */
    @GetMapping("/filter")
    @Deprecated
    public ResponseEntity<List<PaymentDTO>> getPaymentsByCompanyIdAndVendorId(
            @RequestParam String companyId,
            @RequestParam String vendorId) {
        List<PaymentDTO> payments = paymentService.getPaymentDTOsByCompanyIdAndVendorId(companyId, vendorId);
        return ResponseEntity.ok(payments);
    }
} 