package com.medhir.rest.service.accountantModule;

import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.accountantModule.PurchaseOrderModel;
import com.medhir.rest.model.accountantModule.VendorModel;
import com.medhir.rest.repository.accountantModule.PurchaseOrderRepository;
import com.medhir.rest.service.company.CompanyService;
import com.medhir.rest.service.settings.DocumentNumberingSettingsService;
import com.medhir.rest.utils.MinioService;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class PurchaseOrderService {
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final MinioService minioService;
    private final VendorService vendorService;
    private final CompanyService companyService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final DocumentNumberingSettingsService documentNumberingSettingsService;


    @Autowired
    public PurchaseOrderService(PurchaseOrderRepository purchaseOrderRepository, MinioService minioService, VendorService vendorService, CompanyService companyService, SnowflakeIdGenerator snowflakeIdGenerator, DocumentNumberingSettingsService documentNumberingSettingsService) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.minioService = minioService;
        this.vendorService = vendorService;
        this.companyService = companyService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.documentNumberingSettingsService = documentNumberingSettingsService;
    }

    public PurchaseOrderModel createPurchaseOrder(PurchaseOrderModel purchaseOrder, MultipartFile attachment) {

        // Validate vendor and company
        companyService.getCompanyById(purchaseOrder.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + purchaseOrder.getCompanyId()));

        vendorService.getVendorById(purchaseOrder.getVendorId());

        // Generate purchase order number if not provided
        String purchaseOrderNumber = purchaseOrder.getPurchaseOrderNumber();
        if (purchaseOrderNumber == null || purchaseOrderNumber.trim().isEmpty()) {
            try {
                purchaseOrderNumber = documentNumberingSettingsService.generateNextPurchaseOrderNumber(purchaseOrder.getCompanyId());
            } catch (ResourceNotFoundException e) {
                throw new ResourceNotFoundException("Document numbering settings not found for company: " + purchaseOrder.getCompanyId() + ". Please configure document numbering settings first.");
            }
            purchaseOrder.setPurchaseOrderNumber(purchaseOrderNumber);
        }

        // Generate purchase order ID
        purchaseOrder.setPurchaseOrderId("PO" + snowflakeIdGenerator.nextId());

        // Handle attachment upload
        if (attachment != null && !attachment.isEmpty()) {
            String url = minioService.uploadBillAttachment(attachment, purchaseOrder.getVendorId());
            purchaseOrder.setAttachmentUrls(Collections.singletonList(url));
        } else {
            purchaseOrder.setAttachmentUrls(Collections.emptyList());
        }

        // Calculate totals with null safety
        Float totalBeforeGST = purchaseOrder.getPurchaseOrderLineItems().stream()
                .map(item -> item.getTotalAmount() != null ? item.getTotalAmount() : 0f)
                .reduce(0f, Float::sum);
        purchaseOrder.setTotalBeforeGST(totalBeforeGST);

        // Calculate total GST with null safety
        Float totalGstPercent = purchaseOrder.getPurchaseOrderLineItems().stream()
                .map(item -> item.getGstPercent() != null ? item.getGstPercent() : 0f)
                .reduce(0f, Float::sum);

        Float averageGstPercent = totalGstPercent / purchaseOrder.getPurchaseOrderLineItems().size();
        Float totalGST = (totalBeforeGST * averageGstPercent) / 100f;
        purchaseOrder.setTotalGST(totalGST);

        // Calculate final amount
        Float finalAmount = totalBeforeGST + totalGST;
        purchaseOrder.setFinalAmount(finalAmount);

        // Set status to DRAFT
        purchaseOrder.setStatus(PurchaseOrderModel.Status.DRAFT);

        return purchaseOrderRepository.save(purchaseOrder);
    }

    public PurchaseOrderModel updatePurchaseOrder(String purchaseOrderId, PurchaseOrderModel updatedPurchaseOrder, MultipartFile attachment) {
        PurchaseOrderModel existingOrder = purchaseOrderRepository.findByPurchaseOrderId(purchaseOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + purchaseOrderId));
        if (updatedPurchaseOrder.getCompanyId() != null && !updatedPurchaseOrder.getCompanyId().equals(updatedPurchaseOrder.getCompanyId())) {
            companyService.getCompanyById(updatedPurchaseOrder.getCompanyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + updatedPurchaseOrder.getCompanyId()));
        }
        // Update the fields
        existingOrder.setVendorId(updatedPurchaseOrder.getVendorId());
        existingOrder.setCompanyId(updatedPurchaseOrder.getCompanyId());
        existingOrder.setPurchaseOrderLineItems(updatedPurchaseOrder.getPurchaseOrderLineItems());
        existingOrder.setPurchaseOrderDate(updatedPurchaseOrder.getPurchaseOrderDate());
        existingOrder.setPurchaseOrderDeliveryDate(updatedPurchaseOrder.getPurchaseOrderDeliveryDate());

        // Attachment logic
        if (attachment != null && !attachment.isEmpty()) {
            String url = minioService.uploadBillAttachment(attachment, updatedPurchaseOrder.getVendorId());
            existingOrder.setAttachmentUrls(Collections.singletonList(url));
        }

        // Recalculate totals with null safety
        Float totalBeforeGST = updatedPurchaseOrder.getPurchaseOrderLineItems().stream()
                .map(item -> item.getTotalAmount() != null ? item.getTotalAmount() : 0f)
                .reduce(0f, Float::sum);
        existingOrder.setTotalBeforeGST(totalBeforeGST);

        // Calculate total GST with null safety
        Float totalGstPercent = updatedPurchaseOrder.getPurchaseOrderLineItems().stream()
                .map(item -> item.getGstPercent() != null ? item.getGstPercent() : 0f)
                .reduce(0f, Float::sum);

        Float averageGstPercent = totalGstPercent / updatedPurchaseOrder.getPurchaseOrderLineItems().size();
        Float totalGST = (totalBeforeGST * averageGstPercent) / 100f;
        existingOrder.setTotalGST(totalGST);

        // Calculate final amount
        Float finalAmount = totalBeforeGST + totalGST;
        existingOrder.setFinalAmount(finalAmount);

        // Optionally update status
        existingOrder.setStatus(updatedPurchaseOrder.getStatus());

        return purchaseOrderRepository.save(existingOrder);
    }

    public List<PurchaseOrderModel> getAllPurchaseOrders() {
        return purchaseOrderRepository.findAll();
    }

    public Optional<PurchaseOrderModel> getPurchaseOrderById(String id) {
        return purchaseOrderRepository.findById(id);
    }

    /**
     * Get the next purchase order number for a company without generating it
     * This method is used by the controller to pre-populate the purchase order number field
     */
    public String getNextPurchaseOrderNumber(String companyId) {
        try {
            return documentNumberingSettingsService.previewNextPurchaseOrderNumber(companyId);
        } catch (ResourceNotFoundException e) {
            throw new ResourceNotFoundException("Document numbering settings not found for company: " + companyId + ". Please configure document numbering settings first.");
        }
    }

    public List<PurchaseOrderModel> getPurchaseOrderByCompanyId(String companyId) {
        // Check if company exists
        companyService.getCompanyById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));
        return purchaseOrderRepository.findAll().stream()
                .filter(v -> companyId.equals(v.getCompanyId()))
                .toList();
    }

    /**
     * Get purchase orders by company ID and vendor ID
     */
    public List<PurchaseOrderModel> getPurchaseOrderByCompanyIdAndVendorId(String companyId, String vendorId) {
        log.info("getPurchaseOrderByCompanyIdAndVendorId called with companyId: {} and vendorId: {}", companyId, vendorId);
        
        // Check if company exists
        try {
            companyService.getCompanyById(companyId)
                    .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));
            log.info("Company validation passed for companyId: {}", companyId);
        } catch (Exception e) {
            log.error("Company validation failed for companyId: {}", companyId, e);
            throw e;
        }
        
        // Check if vendor exists
        try {
            vendorService.getVendorById(vendorId);
            log.info("Vendor validation passed for vendorId: {}", vendorId);
        } catch (Exception e) {
            log.error("Vendor validation failed for vendorId: {}", vendorId, e);
            throw e;
        }
        
        List<PurchaseOrderModel> result = purchaseOrderRepository.findByCompanyIdAndVendorId(companyId, vendorId);
        log.info("Repository query returned {} purchase orders for companyId: {} and vendorId: {}", result.size(), companyId, vendorId);
        
        return result;
    }
}