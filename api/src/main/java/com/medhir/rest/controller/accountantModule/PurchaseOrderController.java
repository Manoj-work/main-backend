package com.medhir.rest.controller.accountantModule;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medhir.rest.model.accountantModule.PurchaseOrderModel;
import com.medhir.rest.model.accountantModule.VendorModel;
import com.medhir.rest.service.accountantModule.PurchaseOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/purchase-orders")
public class PurchaseOrderController {
    private final PurchaseOrderService purchaseOrderService;

    @Autowired
    public PurchaseOrderController(PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PurchaseOrderModel> createPurchaseOrder(
            @RequestPart("purchaseOrder") String purchaseOrderJson,
            @RequestPart(value = "attachment", required = false) MultipartFile attachment
    ) throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        PurchaseOrderModel purchaseOrder = mapper.readValue(purchaseOrderJson, PurchaseOrderModel.class);
        PurchaseOrderModel created = purchaseOrderService.createPurchaseOrder(purchaseOrder, attachment);
        return ResponseEntity.ok(created);
    }

    @GetMapping
    public ResponseEntity<List<PurchaseOrderModel>> getAllPurchaseOrders() {
        List<PurchaseOrderModel> orders = purchaseOrderService.getAllPurchaseOrders();
        return ResponseEntity.ok(orders);
    }
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PurchaseOrderModel> updatePurchaseOrder(
            @PathVariable("id") String id,
            @RequestPart("purchaseOrder") String purchaseOrderJson,
            @RequestPart(value = "attachment", required = false) MultipartFile attachment
    ) throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        PurchaseOrderModel updatedOrder = mapper.readValue(purchaseOrderJson, PurchaseOrderModel.class);
        PurchaseOrderModel result = purchaseOrderService.updatePurchaseOrder(id, updatedOrder, attachment);
        return ResponseEntity.ok(result);
    }

    /**
     * Get the next auto-generated purchase order number for a company
     * This endpoint can be used by frontend to pre-populate the purchase order number field
     */
//    @GetMapping("/next-number/company/{companyId}")
//    public ResponseEntity<Map<String, String>> getNextPurchaseOrderNumber(@PathVariable String companyId) {
//        try {
//            String nextNumber = purchaseOrderService.getNextPurchaseOrderNumber(companyId);
//            return ResponseEntity.ok(Map.of("nextPurchaseOrderNumber", nextNumber));
//        } catch (Exception e) {
//            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
//        }
//    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseOrderModel> getPurchaseOrderById(@PathVariable String id) {
        return purchaseOrderService.getPurchaseOrderById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/company/{companyId}")
    public ResponseEntity<List<PurchaseOrderModel>> getVendorsByCompanyId(@PathVariable String companyId) {
        return ResponseEntity.ok(purchaseOrderService.getPurchaseOrderByCompanyId(companyId));
    }

    /**
     * Get purchase orders by company ID and vendor ID
     * Example: GET /purchase-orders?companyId=123&vendorId=456
     */
    @GetMapping("/filter")
    public ResponseEntity<List<PurchaseOrderModel>> getPurchaseOrdersByCompanyIdAndVendorId(
            @RequestParam String companyId,
            @RequestParam String vendorId) {
        List<PurchaseOrderModel> purchaseOrders = purchaseOrderService.getPurchaseOrderByCompanyIdAndVendorId(companyId, vendorId);
        return ResponseEntity.ok(purchaseOrders);
    }
} 