package com.medhir.rest.service.accountantModule;

import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.accountantModule.PurchaseOrderModel;
import com.medhir.rest.repository.accountantModule.PurchaseOrderRepository;
import com.medhir.rest.service.company.CompanyService;
import com.medhir.rest.service.settings.DocumentNumberingSettingsService;
import com.medhir.rest.utils.MinioService;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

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
        BigDecimal totalBeforeGST = purchaseOrder.getPurchaseOrderLineItems().stream()
                .map(item -> item.getTotalAmount() != null ? item.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        purchaseOrder.setTotalBeforeGST(totalBeforeGST);

        // Calculate total GST with null safety
        BigDecimal totalGstPercent = purchaseOrder.getPurchaseOrderLineItems().stream()
                .map(item -> item.getGstPercent() != null ? item.getGstPercent() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal averageGstPercent = totalGstPercent.divide(BigDecimal.valueOf(purchaseOrder.getPurchaseOrderLineItems().size()), 2, BigDecimal.ROUND_HALF_UP);
        BigDecimal totalGST = totalBeforeGST.multiply(averageGstPercent).divide(BigDecimal.valueOf(100), 2, BigDecimal.ROUND_HALF_UP);
        purchaseOrder.setTotalGST(totalGST);

        // Calculate final amount
        BigDecimal finalAmount = totalBeforeGST.add(totalGST);
        purchaseOrder.setFinalAmount(finalAmount);

        // Set status to DRAFT
        purchaseOrder.setStatus(PurchaseOrderModel.Status.DRAFT);

        return purchaseOrderRepository.save(purchaseOrder);
    }
    
    public PurchaseOrderModel updatePurchaseOrder(String purchaseOrderId, PurchaseOrderModel updatedPurchaseOrder, MultipartFile attachment) {
        PurchaseOrderModel existingOrder = purchaseOrderRepository.findByPurchaseOrderId(purchaseOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + purchaseOrderId));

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
        BigDecimal totalBeforeGST = updatedPurchaseOrder.getPurchaseOrderLineItems().stream()
                .map(item -> item.getTotalAmount() != null ? item.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        existingOrder.setTotalBeforeGST(totalBeforeGST);

        // Calculate total GST with null safety
        BigDecimal totalGstPercent = updatedPurchaseOrder.getPurchaseOrderLineItems().stream()
                .map(item -> item.getGstPercent() != null ? item.getGstPercent() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal averageGstPercent = totalGstPercent.divide(BigDecimal.valueOf(updatedPurchaseOrder.getPurchaseOrderLineItems().size()), 2, BigDecimal.ROUND_HALF_UP);
        BigDecimal totalGST = totalBeforeGST.multiply(averageGstPercent).divide(BigDecimal.valueOf(100), 2, BigDecimal.ROUND_HALF_UP);
        existingOrder.setTotalGST(totalGST);

        // Calculate final amount
        BigDecimal finalAmount = totalBeforeGST.add(totalGST);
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
} 