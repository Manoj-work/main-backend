package com.medhir.rest.service.accountantModule;

import com.medhir.rest.dto.accountantModule.receipt.ReceiptCreateDTO;
import com.medhir.rest.dto.accountantModule.receipt.ReceiptResponse;
import com.medhir.rest.dto.accountantModule.receipt.UnallocatedReceiptsResponse;
import com.medhir.rest.exception.DuplicateResourceException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.mapper.accountantModule.ReceiptMapper;
import com.medhir.rest.model.accountantModule.Customer;
import com.medhir.rest.model.accountantModule.Invoice;
import com.medhir.rest.model.accountantModule.Receipt;
import com.medhir.rest.model.accountantModule.VendorModel;
import com.medhir.rest.repository.accountantModule.CustomerRepository;
import com.medhir.rest.repository.accountantModule.InvoiceRepository;
import com.medhir.rest.repository.accountantModule.ReceiptRepository;
import com.medhir.rest.model.sales.LeadModel;
import com.medhir.rest.repository.sales.LeadRepository;
import com.medhir.rest.service.company.CompanyService;
import com.medhir.rest.service.settings.DocumentNumberingSettingsService;
import com.medhir.rest.utils.MinioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReceiptService {

    private final ReceiptRepository receiptRepository;
    private final InvoiceRepository invoiceRepository;
    private final ReceiptMapper receiptMapper;
    private final CustomerRepository customerRepository;
    private final DocumentNumberingSettingsService documentNumberingSettingsService;

    @Autowired
    private LeadRepository leadRepository;

    @Autowired
    private MinioService minioService;

    @Autowired
    private CompanyService companyService;

    @Transactional
//    public Receipt createReceipt(ReceiptCreateDTO dto,MultipartFile attachment) {
//        companyService.getCompanyById(dto.getCompanyId())
//                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + dto.getCompanyId()));
//
//
//        // Generate receipt number if not provided
//        String receiptNumber = dto.getReceiptNumber();
//        if (receiptNumber == null || receiptNumber.trim().isEmpty()) {
//            try {
//                receiptNumber = documentNumberingSettingsService.generateNextReceiptNumber(dto.getCompanyId());
//            } catch (ResourceNotFoundException e) {
//                throw new ResourceNotFoundException("Document numbering settings not found for company: " + dto.getCompanyId() + ". Please configure document numbering settings first.");
//            }
//        }
////
////        if (receiptRepository.existsByReceiptNumberAndCompanyId(receiptNumber, dto.getCompanyId())) {
////            throw new DuplicateResourceException("Receipt number already exists for the company: " + receiptNumber);
////        }
//
//
//
//        LeadModel project = leadRepository.findByLeadId(dto.getProjectId())
//                .orElseThrow(() -> new ResourceNotFoundException("Project not found with  ID: " + dto.getProjectId()));
//
//
//        Receipt receipt = receiptMapper.toReceipt(dto);
////        receipt.setCompanyId(dto.getCompanyId());
//        // Set the generated receipt number
//        receipt.setReceiptNumber(receiptNumber);
//
//
//        if (attachment != null && !attachment.isEmpty()) {
//            String url = minioService.uploadReceiptAttachment(attachment, receiptNumber);
////            dto.setReceiptFileUrl(Collections.singletonList(url));
//            receipt.setReceiptFileUrl(url);
//            dto.setReceiptFileUrl(url);
//        } else {
////            dto.setAttachmentUrls(null);
//            dto.setReceiptFileUrl(null);
//        }
//
//        Float totalAllocated = 0F;
//        List<Receipt.LinkedInvoice> linkedInvoices = new ArrayList<>();
//
//        if (dto.getLinkedInvoices() != null && !dto.getLinkedInvoices().isEmpty()) {
//            for (ReceiptCreateDTO.LinkedInvoiceDTO linked : dto.getLinkedInvoices()) {
//
//                // Find the invoice by number
//                Invoice invoice = invoiceRepository.findByInvoiceNumber(linked.getInvoiceNumber())
//                        .orElseThrow(() -> new ResourceNotFoundException(
//                                "Invoice not found: " + linked.getInvoiceNumber()));
//
//                if (!invoice.getProjectId().equals(dto.getProjectId())) {
//                    throw new IllegalArgumentException(
//                            "Invoice " + invoice.getInvoiceNumber() +
//                                    " does not belong to project " + dto.getProjectId());
//                }
//
//                // Update invoice's amount received
//                Float existingReceived = invoice.getAmountReceived() != null ? invoice.getAmountReceived() : 0f;
//                Float updatedReceived = existingReceived + linked.getAmountAllocated();
//                invoice.setAmountReceived(updatedReceived);
//
//                // Update invoice status
//                Float amountRemaining = invoice.getTotalAmount() - updatedReceived;
//                if (amountRemaining <= 0) {
//                    invoice.setStatus(Invoice.Status.PAID);
//                } else if (updatedReceived > 0) {
//                    invoice.setStatus(Invoice.Status.PARTIALLYPAID);
//                } else {
//                    invoice.setStatus(Invoice.Status.PENDING);
//                }
//
//                // Add linked receipt info in the invoice
//                invoice.getLinkedReceipts().add(
//                        Invoice.LinkedReceipt.builder()
//                                .receiptNumber(receipt.getReceiptNumber())
//                                .amountAllocated(linked.getAmountAllocated())
//                                .build()
//                );
//
//                invoiceRepository.save(invoice);
//
//                // Add linked invoice info to receipt
//                linkedInvoices.add(
//                        Receipt.LinkedInvoice.builder()
//                                .invoiceNumber(invoice.getInvoiceNumber())
//                                .amountAllocated(linked.getAmountAllocated())
//                                .build()
//                );
//
//                totalAllocated = totalAllocated + linked.getAmountAllocated();
//            }
//        }
//
////        if (totalAllocated.compareTo(dto.getAmountReceived()) > 0) {
////            throw new RuntimeException("Allocated amount exceeds total received amount!");
////        }
//
//        receipt.setLinkedInvoices(linkedInvoices);
//        receipt.setAllocatedAmount(totalAllocated);
//
//        return receiptRepository.save(receipt);
//    }

    public Receipt createReceipt(ReceiptCreateDTO dto, MultipartFile attachment) {

        if (dto.getCompanyId() == null || dto.getCompanyId().trim().isEmpty()) {
            throw new IllegalArgumentException("Company ID is required for receipt creation.");
        }

        companyService.getCompanyById(dto.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + dto.getCompanyId()));

        // Generate receipt number if not provided
        String receiptNumber = dto.getReceiptNumber();
        if (receiptNumber == null || receiptNumber.trim().isEmpty()) {
            try {
                receiptNumber = documentNumberingSettingsService.generateNextReceiptNumber(dto.getCompanyId());
            } catch (ResourceNotFoundException e) {
                throw new ResourceNotFoundException("Document numbering settings not found for company: "
                        + dto.getCompanyId() + ". Please configure document numbering settings first.");
            }
        }

        // Check duplicate receipt number *within company*
        if (receiptRepository.existsByReceiptNumberAndCompanyId(receiptNumber, dto.getCompanyId())) {
            throw new DuplicateResourceException("Receipt number already exists in this company: " + receiptNumber);
        }

        // Map DTO to Receipt entity
        Receipt receipt = receiptMapper.toReceipt(dto);

        // Set generated receipt number and companyId
        receipt.setReceiptNumber(receiptNumber);
        receipt.setCompanyId(dto.getCompanyId());

        // Handle file upload
        if (attachment != null && !attachment.isEmpty()) {
            String url = minioService.uploadReceiptAttachment(attachment, receiptNumber);
            receipt.setReceiptFileUrl(url);
        } else {
            receipt.setReceiptFileUrl(null);
        }

        Float totalAllocated = 0F;
        List<Receipt.LinkedInvoice> linkedInvoices = new ArrayList<>();

        if (dto.getLinkedInvoices() != null && !dto.getLinkedInvoices().isEmpty()) {
            for (ReceiptCreateDTO.LinkedInvoiceDTO linked : dto.getLinkedInvoices()) {

                // Fetch invoice - company wise
                Invoice invoice = invoiceRepository.findByInvoiceNumberAndCompanyId(linked.getInvoiceNumber(), dto.getCompanyId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Invoice not found in this company: " + linked.getInvoiceNumber()
                        ));

                if (!invoice.getProjectId().equals(dto.getProjectId())) {
                    throw new IllegalArgumentException(
                            "Invoice " + invoice.getInvoiceNumber() +
                                    " does not belong to project " + dto.getProjectId());
                }

                // Update invoice’s amount received
                Float existingReceived = invoice.getAmountReceived() != null ? invoice.getAmountReceived() : 0f;
                Float updatedReceived = existingReceived + linked.getAmountAllocated();
                invoice.setAmountReceived(updatedReceived);

                // Update invoice status
                Float amountRemaining = invoice.getTotalAmount() - updatedReceived;
                if (amountRemaining <= 0) {
                    invoice.setStatus(Invoice.Status.PAID);
                } else if (updatedReceived > 0) {
                    invoice.setStatus(Invoice.Status.PARTIALLYPAID);
                } else {
                    invoice.setStatus(Invoice.Status.PENDING);
                }

                // Link receipt to invoice
                invoice.getLinkedReceipts().add(
                        Invoice.LinkedReceipt.builder()
                                .receiptNumber(receipt.getReceiptNumber())
                                .amountAllocated(linked.getAmountAllocated())
                                .build()
                );

                invoiceRepository.save(invoice);

                // Add linked invoice to receipt
                linkedInvoices.add(
                        Receipt.LinkedInvoice.builder()
                                .invoiceNumber(invoice.getInvoiceNumber())
                                .amountAllocated(linked.getAmountAllocated())
                                .build()
                );

                totalAllocated += linked.getAmountAllocated();
            }
        }

        receipt.setLinkedInvoices(linkedInvoices);
        receipt.setAllocatedAmount(totalAllocated);

        return receiptRepository.save(receipt);
    }



    public ReceiptResponse getReceiptByNumber(String receiptNumber,String companyId) {

        Receipt receipt = receiptRepository.findByReceiptNumberAndCompanyId(receiptNumber, companyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Receipt not found with number: " + receiptNumber + " for company: " + companyId));
        // Since you're using leadId as projectId
        LeadModel lead = leadRepository.findByLeadId(receipt.getProjectId()).orElse(null);
        Customer customer = customerRepository.findByCustomerId(receipt.getCustomerId()).orElse(null);

        ReceiptResponse.ProjectInfo projectInfo = (lead != null)
                ? new ReceiptResponse.ProjectInfo(
                lead.getLeadId(),
                lead.getProjectId(),
                lead.getAddress()
        )
                : null;

        ReceiptResponse.CustomerInfo customerInfo = (customer != null)
                ? new ReceiptResponse.CustomerInfo(
                customer.getCustomerId(),
                customer.getCustomerName()
        )
                : null;

        List<ReceiptResponse.LinkedInvoice> linkedInvoices = receipt.getLinkedInvoices().stream()
                .map(linked -> new ReceiptResponse.LinkedInvoice(
                        linked.getInvoiceNumber(),
                        linked.getAmountAllocated()
                ))
                .collect(Collectors.toList());

        return new ReceiptResponse(
                receipt.getId(),
                projectInfo,
                customerInfo,
                receipt.getReceiptNumber(),
                receipt.getReceiptDate(),
                receipt.getAmountReceived(),
                receipt.getAllocatedAmount(),
                receipt.getAmountReceived() - receipt.getAllocatedAmount(),
                receipt.getPaymentMethod(),
                receipt.getPaymentTransactionId(),
                linkedInvoices,
                receipt.getReceiptFileUrl()
//                receipt.getAttachmentUrls()
        );
    }



    public List<ReceiptResponse> getAllReceipts(String companyId) {
        log.info("Fetching all receipts for companyId: {}", companyId);
        
        // Debug: Check all receipts in database to see their companyId values
        List<Receipt> allReceipts = receiptRepository.findAll();
        log.info("Total receipts in database: {}", allReceipts.size());
        allReceipts.forEach(receipt -> 
            log.debug("Receipt {} has companyId: {}", receipt.getReceiptNumber(), receipt.getCompanyId())
        );
        
        List<Receipt> receipts = receiptRepository.findAllByCompanyId(companyId);
        log.info("Found {} receipts for companyId: {}", receipts.size(), companyId);

        if (receipts.isEmpty()) {
            log.warn("No receipts found for companyId: {}", companyId);
            return List.of();
        }

        Set<String> projectIds = receipts.stream()
                .map(Receipt::getProjectId)
                .collect(Collectors.toSet());

        Set<String> customerIds = receipts.stream()
                .map(Receipt::getCustomerId)
                .collect(Collectors.toSet());

        log.info("Project IDs: {}, Customer IDs: {}", projectIds, customerIds);

        // Fetch from LeadRepository instead of ProjectRepository
        List<LeadModel> projects = leadRepository.findAllByLeadIdIn(projectIds);
        log.info("Found {} projects", projects.size());

        List<Customer> customers = customerRepository.findAllByCustomerIdIn(customerIds);
        log.info("Found {} customers", customers.size());

        // Map projectId to LeadModel
        Map<String, LeadModel> projectMap = projects.stream()
                .collect(Collectors.toMap(LeadModel::getLeadId, p -> p));

        Map<String, Customer> customerMap = customers.stream()
                .collect(Collectors.toMap(Customer::getCustomerId, c -> c));

        return receipts.stream().map(receipt -> {

            LeadModel project = projectMap.get(receipt.getProjectId());
            Customer customer = customerMap.get(receipt.getCustomerId());

            ReceiptResponse.ProjectInfo projectInfo = (project != null)
                    ? new ReceiptResponse.ProjectInfo(
                    project.getLeadId(),
                    project.getProjectId()  ,
                    project.getAddress()
            )
                    : null;

            ReceiptResponse.CustomerInfo customerInfo = (customer != null)
                    ? new ReceiptResponse.CustomerInfo(
                    customer.getCustomerId(),
                    customer.getCustomerName()
            )
                    : null;

            List<ReceiptResponse.LinkedInvoice> linkedInvoices = receipt.getLinkedInvoices().stream()
                    .map(linked -> new ReceiptResponse.LinkedInvoice(
                            linked.getInvoiceNumber(),
                            linked.getAmountAllocated()
                    ))
                    .collect(Collectors.toList());

            return new ReceiptResponse(
                    receipt.getId(),
                    projectInfo,
                    customerInfo,
                    receipt.getReceiptNumber(),
                    receipt.getReceiptDate(),
                    receipt.getAmountReceived(),
                    receipt.getAllocatedAmount(),
                    receipt.getAmountReceived() - receipt.getAllocatedAmount(),
                    receipt.getPaymentMethod(),
                    receipt.getPaymentTransactionId(),
                    linkedInvoices,
                    receipt.getReceiptFileUrl()
//                    receipt.getAttachmentUrls()
            );

        }).collect(Collectors.toList());
    }



    public List<ReceiptResponse> getReceiptsByProjectId(String projectId,String companyId) {
        log.info("Fetching receipts for projectId: {} and companyId: {}", projectId, companyId);

        List<Receipt> receipts = receiptRepository.findAllByProjectIdAndCompanyId(projectId, companyId);
        log.info("Found {} receipts for projectId: {} and companyId: {}", receipts.size(), projectId, companyId);

        if (receipts.isEmpty()) {
            log.warn("No receipts found for projectId: {} and companyId: {}", projectId, companyId);
            return List.of();
        }

        Set<String> customerIds = receipts.stream()
                .map(Receipt::getCustomerId)
                .collect(Collectors.toSet());

        // projectId is actually leadId in your domain
        LeadModel lead = leadRepository.findByLeadId(projectId).orElse(null);

        List<Customer> customers = customerRepository.findAllByCustomerIdIn(customerIds);

        Map<String, Customer> customerMap = customers.stream()
                .collect(Collectors.toMap(Customer::getCustomerId, c -> c));

        return receipts.stream().map(receipt -> {

            Customer customer = customerMap.get(receipt.getCustomerId());

            ReceiptResponse.ProjectInfo projectInfo = (lead != null)
                    ? new ReceiptResponse.ProjectInfo(
                    lead.getLeadId(),
                    lead.getProjectId(),
                    lead.getAddress()
            )
                    : null;

            ReceiptResponse.CustomerInfo customerInfo = (customer != null)
                    ? new ReceiptResponse.CustomerInfo(
                    customer.getCustomerId(),
                    customer.getCustomerName()
            )
                    : null;

            List<ReceiptResponse.LinkedInvoice> linkedInvoices = receipt.getLinkedInvoices().stream()
                    .map(linked -> new ReceiptResponse.LinkedInvoice(
                            linked.getInvoiceNumber(),
                            linked.getAmountAllocated()
                    ))
                    .collect(Collectors.toList());

            return new ReceiptResponse(
                    receipt.getId(),
                    projectInfo,
                    customerInfo,
                    receipt.getReceiptNumber(),
                    receipt.getReceiptDate(),
                    receipt.getAmountReceived(),
                    receipt.getAllocatedAmount(),
                    receipt.getAmountReceived() - receipt.getAllocatedAmount(),
                    receipt.getPaymentMethod(),
                    receipt.getPaymentTransactionId(),
//
                    linkedInvoices,
                    receipt.getReceiptFileUrl()
//                    receipt.getAttachmentUrls()
            );

        }).collect(Collectors.toList());
    }



    public UnallocatedReceiptsResponse getUnallocatedReceipts(String projectId,String companyId) {
        List<Receipt> receipts = receiptRepository.findAllByProjectIdAndCompanyId(projectId, companyId);

        if (receipts.isEmpty()) {
            return new UnallocatedReceiptsResponse(List.of(), 0f);
        }

        // Fetch the associated Lead (project)
        LeadModel lead = leadRepository.findByProjectId(projectId).orElse(null);

        // Get all unique customerIds from the receipts
        Set<String> customerIds = receipts.stream()
                .map(Receipt::getCustomerId)
                .collect(Collectors.toSet());

        List<Customer> customers = customerRepository.findAllByCustomerIdIn(customerIds);
        Map<String, Customer> customerMap = customers.stream()
                .collect(Collectors.toMap(Customer::getCustomerId, c -> c));

        List<ReceiptResponse> unallocatedReceipts = receipts.stream()
                .filter(r -> (r.getAmountReceived() - 
                        (r.getAllocatedAmount() != null ? r.getAllocatedAmount() : 0f)) > 0)
                .map(r -> {
                    Float allocated = r.getAllocatedAmount() != null ? r.getAllocatedAmount() : 0f;
                    Customer customer = customerMap.get(r.getCustomerId());

                    ReceiptResponse.ProjectInfo projectInfo = (lead != null)
                            ? new ReceiptResponse.ProjectInfo(lead.getLeadId(), lead.getProjectId(), lead.getAddress())
                            : null;

                    ReceiptResponse.CustomerInfo customerInfo = (customer != null)
                            ? new ReceiptResponse.CustomerInfo(customer.getCustomerId(), customer.getCustomerName())
                            : null;

                    return new ReceiptResponse(
                            r.getId(),
                            projectInfo,
                            customerInfo,
                            r.getReceiptNumber(),
                            r.getReceiptDate(),
                            r.getAmountReceived(),
                            allocated,
                            r.getAmountReceived() - allocated,
                            r.getPaymentMethod(),
                            r.getPaymentTransactionId(),
                            List.of(),
                            r.getReceiptFileUrl()
//                            r.getAttachmentUrls()
                    );
                }).toList();

        Float totalUnallocated = unallocatedReceipts.stream()
                .map(ReceiptResponse::getUnallocatedAmount)
                .reduce(0f, Float::sum);

        return new UnallocatedReceiptsResponse(unallocatedReceipts, totalUnallocated);
    }


    public String getNextReceiptNumber(String companyId) {
        try {
            return documentNumberingSettingsService.previewNextReceiptNumber(companyId);
        } catch (ResourceNotFoundException e) {
            throw new ResourceNotFoundException("Document numbering settings not found for company: " + companyId + ". Please configure document numbering settings first.");
        }
    }

    /**
     * Debug method to find receipts with null companyId and optionally fix them
     * This method should be used only for debugging and fixing existing data issues
     */


    public List<Receipt> getReceiptsByCompanyId(String companyId) {
        // Check if company exists
        companyService.getCompanyById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));
        return receiptRepository.findAll().stream()
                .filter(v -> companyId.equals(v.getCompanyId()))
                .toList();
    }
}