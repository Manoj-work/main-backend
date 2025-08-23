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
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;

@Slf4j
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
    public ResponseEntity<List<PurchaseOrderModel>> getAllPurchaseOrders(
            @RequestParam(value = "companyId", required = false) String companyId,
            @RequestParam(value = "vendorId", required = false) String vendorId) {
        
        log.info("getAllPurchaseOrders called with companyId: {}, vendorId: {}", companyId, vendorId);
        
        // If both companyId and vendorId are provided, filter by both
        if (companyId != null && vendorId != null) {
            log.info("Filtering purchase orders by companyId: {} and vendorId: {}", companyId, vendorId);
            try {
                List<PurchaseOrderModel> purchaseOrders = purchaseOrderService.getPurchaseOrderByCompanyIdAndVendorId(companyId, vendorId);
                log.info("Found {} purchase orders for companyId: {} and vendorId: {}", purchaseOrders.size(), companyId, vendorId);
                return ResponseEntity.ok(purchaseOrders);
            } catch (Exception e) {
                log.error("Error getting purchase orders by companyId: {} and vendorId: {}", companyId, vendorId, e);
                throw e;
            }
        }
        
        // If only companyId is provided, filter by company
        if (companyId != null) {
            log.info("Filtering purchase orders by companyId: {}", companyId);
            try {
                List<PurchaseOrderModel> purchaseOrders = purchaseOrderService.getPurchaseOrderByCompanyId(companyId);
                log.info("Found {} purchase orders for companyId: {}", purchaseOrders.size(), companyId);
                return ResponseEntity.ok(purchaseOrders);
            } catch (Exception e) {
                log.error("Error getting purchase orders by companyId: {}", companyId, e);
                throw e;
            }
        }
        
        // If no parameters provided, return all purchase orders
        log.info("No filters provided, returning all purchase orders");
        List<PurchaseOrderModel> orders = purchaseOrderService.getAllPurchaseOrders();
        log.info("Found {} total purchase orders", orders.size());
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
     * Test endpoint to verify API is working
     */
    @GetMapping("/test")
    public ResponseEntity<Map<String, String>> testEndpoint() {
        log.info("Test endpoint called");
        return ResponseEntity.ok(Map.of("message", "Purchase Order API is working", "timestamp", String.valueOf(System.currentTimeMillis())));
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
     * @deprecated Use GET /purchase-orders?companyId=123&vendorId=456 instead
     */
    @GetMapping("/filter")
    @Deprecated
    public ResponseEntity<List<PurchaseOrderModel>> getPurchaseOrdersByCompanyIdAndVendorId(
            @RequestParam String companyId,
            @RequestParam String vendorId) {
        List<PurchaseOrderModel> purchaseOrders = purchaseOrderService.getPurchaseOrderByCompanyIdAndVendorId(companyId, vendorId);
        return ResponseEntity.ok(purchaseOrders);
    }
} 