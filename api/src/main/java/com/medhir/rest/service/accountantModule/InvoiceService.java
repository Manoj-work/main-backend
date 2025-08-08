package com.medhir.rest.service.accountantModule;

import com.medhir.rest.dto.accountantModule.invoice.InvoiceCreateDTO;
import com.medhir.rest.dto.accountantModule.invoice.InvoiceResponse;
import com.medhir.rest.exception.DuplicateResourceException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.mapper.accountantModule.InvoiceMapper;
import com.medhir.rest.model.accountantModule.Customer;
import com.medhir.rest.model.accountantModule.Invoice;
import com.medhir.rest.model.accountantModule.Receipt;
import com.medhir.rest.repository.accountantModule.CustomerRepository;
import com.medhir.rest.repository.accountantModule.InvoiceRepository;
import com.medhir.rest.repository.accountantModule.ReceiptRepository;
import com.medhir.rest.model.sales.LeadModel;
import com.medhir.rest.repository.sales.LeadRepository;
import com.medhir.rest.service.settings.DocumentNumberingSettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    @Autowired
    private LeadRepository leadRepository;

    private final InvoiceRepository invoiceRepository;
    private final InvoiceMapper invoiceMapper;
    private final CustomerRepository customerRepository;
    private final ReceiptRepository receiptRepository;
    private final DocumentNumberingSettingsService documentNumberingSettingsService;

    @Transactional
    public Invoice createInvoice(InvoiceCreateDTO dto) {

        // Generate invoice number if not provided
        String invoiceNumber = dto.getInvoiceNumber();
        if (invoiceNumber == null || invoiceNumber.trim().isEmpty()) {
            try {
                invoiceNumber = documentNumberingSettingsService.generateNextInvoiceNumber(dto.getCompanyId());
            } catch (ResourceNotFoundException e) {
                // Try to create default settings and then generate number
                try {
                    documentNumberingSettingsService.createDefaultDocumentNumberingSettings(dto.getCompanyId(), null);
                    invoiceNumber = documentNumberingSettingsService.generateNextInvoiceNumber(dto.getCompanyId());
                } catch (Exception ex) {
                    throw new ResourceNotFoundException("Failed to create document numbering settings for company: " + dto.getCompanyId() + ". Please configure document numbering settings manually.");
                }
            }
        }

        // Check for duplicate invoice number
        if (invoiceRepository.existsByInvoiceNumber(invoiceNumber)) {
            throw new DuplicateResourceException("Invoice number already exists: " + invoiceNumber);
        }

        // Map DTO to Invoice model (basic fields, items, totals, etc.)
        Invoice invoice = invoiceMapper.toInvoice(dto);
        
        // Set the generated invoice number
        invoice.setInvoiceNumber(invoiceNumber);

        // Allocate linked receipts if provided
        Float totalAllocated = 0F;

        if (dto.getLinkedReceipts() != null && !dto.getLinkedReceipts().isEmpty()) {

            for (InvoiceCreateDTO.LinkedReceiptDTO linked : dto.getLinkedReceipts()) {

                // Fetch the receipt
                Receipt receipt = receiptRepository.findByReceiptNumber(linked.getReceiptNumber())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Receipt not found: " + linked.getReceiptNumber()
                        ));

                // Calculate how much is unallocated
                Float receiptAllocated = receipt.getAllocatedAmount() != null ? receipt.getAllocatedAmount() : 0f;
                Float receiptAvailable = receipt.getAmountReceived() - receiptAllocated;

                // Check for over-allocation
                if (linked.getAmountAllocated() > receiptAvailable) {
                    throw new IllegalArgumentException(
                            "Cannot allocate " + linked.getAmountAllocated() + " from receipt "
                                    + linked.getReceiptNumber() + ". Available: " + receiptAvailable);
                }

                // Update Receipt's linkedInvoices
                receipt.getLinkedInvoices().add(
                        Receipt.LinkedInvoice.builder()
                                .invoiceNumber(invoiceNumber)
                                .amountAllocated(linked.getAmountAllocated())
                                .build()
                );

                // Update Receipt's allocated amount
                receipt.setAllocatedAmount(receiptAllocated + linked.getAmountAllocated());

                receiptRepository.save(receipt);

                // Add LinkedReceipt in Invoice
                invoice.getLinkedReceipts().add(
                        Invoice.LinkedReceipt.builder()
                                .receiptNumber(linked.getReceiptNumber())
                                .amountAllocated(linked.getAmountAllocated())
                                .build()
                );

                totalAllocated = totalAllocated + linked.getAmountAllocated();
            }
        }

        // Set Invoice amountReceived, update amountRemaining, update status
        invoice.setAmountReceived(totalAllocated);

        Float amountRemaining = invoice.getTotalAmount() - totalAllocated;

        if (amountRemaining <= 0) {
            invoice.setStatus(Invoice.Status.PAID);
        } else if (totalAllocated > 0) {
            invoice.setStatus(Invoice.Status.PARTIALLYPAID);
        } else {
            invoice.setStatus(Invoice.Status.PENDING);
        }

        // Save the invoice with all links
        return invoiceRepository.save(invoice);
    }


    public InvoiceResponse getInvoiceByNumber(String invoiceNumber) {
        Invoice invoice = invoiceRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with number: " + invoiceNumber));

        // Fetch related Project and Customer by their IDs
        LeadModel project = leadRepository.findByProjectId(invoice.getProjectId()).orElse(null);
        Customer customer = customerRepository.findByCustomerId(invoice.getCustomerId()).orElse(null);

        InvoiceResponse.ProjectInfo projectInfo = (project != null)
                ? new InvoiceResponse.ProjectInfo(project.getProjectId(), project.getProjectName(), project.getAddress())
                : null;

        InvoiceResponse.CustomerInfo customerInfo = (customer != null)
                ? new InvoiceResponse.CustomerInfo(customer.getCustomerId(), customer.getCustomerName())
                : null;

        List<InvoiceResponse.InvoiceItem> items = invoice.getItems().stream()
                .map(item -> new InvoiceResponse.InvoiceItem(
                        item.getItemName(),
                        item.getDescription(),
                        item.getHsnOrSac(),
                        item.getQuantity(),
                        item.getUom(),
                        (float) item.getRate(),
                        (float) item.getGstPercentage(),
                        (float) item.getTotal()
                ))
                .collect(Collectors.toList());
        List<InvoiceResponse.LinkedReceiptInfo> linkedReceipts = invoice.getLinkedReceipts() != null
                ? invoice.getLinkedReceipts().stream()
                .map(lr -> new InvoiceResponse.LinkedReceiptInfo(
                        lr.getReceiptNumber(),
                        lr.getAmountAllocated()
                ))
                .collect(Collectors.toList())
                : List.of();

        return new InvoiceResponse(
                invoice.getId(),
                projectInfo,
                customerInfo,
                invoice.getInvoiceNumber(),
                invoice.getInvoiceDate(),
                invoice.getDueDate(),
                invoice.getSubtotal(),
                invoice.getTotalGst(),
                invoice.getTotalAmount(),
                invoice.getAmountReceived(),
                invoice.getAmountRemaining(),
                items,
                invoice.getStatus().name(),
                linkedReceipts
        );
    }



    public List<InvoiceResponse> getAllInvoices() {
        // Get all invoices
        List<Invoice> invoices = invoiceRepository.findAll();

        // Collect unique projectIds from invoices (these actually corresponds to leadIds)
        Set<String> leadIds = invoices.stream()
                .map(Invoice::getProjectId) // projectId here corresponds to leadId in LeadModel
                .collect(Collectors.toSet());

        Set<String> customerIds = invoices.stream()
                .map(Invoice::getCustomerId)
                .collect(Collectors.toSet());

        // Fetch all related projects with correct method (by leadId)
        List<LeadModel> projects = leadRepository.findAllByLeadIdIn(leadIds);

        // Fetch customers as earlier
        List<Customer> customers = customerRepository.findAllByCustomerIdIn(customerIds);

        Map<String, LeadModel> projectMap = projects.stream()
                .collect(Collectors.toMap(LeadModel::getLeadId, p -> p));

        Map<String, Customer> customerMap = customers.stream()
                .collect(Collectors.toMap(Customer::getCustomerId, c -> c));

        return invoices.stream().map(invoice -> {
            LeadModel project = projectMap.get(invoice.getProjectId());
            Customer customer = customerMap.get(invoice.getCustomerId());

            InvoiceResponse.ProjectInfo projectInfo = (project != null)
                    ? new InvoiceResponse.ProjectInfo(
                    project.getLeadId(),        // note: changed from getProjectId()
                    project.getProjectName(),
                    project.getAddress()
            )
                    : null;

            InvoiceResponse.CustomerInfo customerInfo = (customer != null)
                    ? new InvoiceResponse.CustomerInfo(
                    customer.getCustomerId(),
                    customer.getCustomerName()
            )
                    : null;

            List<InvoiceResponse.InvoiceItem> items = invoice.getItems().stream()
                    .map(item -> new InvoiceResponse.InvoiceItem(
                            item.getItemName(),
                            item.getDescription(),
                            item.getHsnOrSac(),
                            item.getQuantity(),
                            item.getUom(),
                            (float) item.getRate(),
                            (float) item.getGstPercentage(),
                            (float) item.getTotal()
                    ))
                    .collect(Collectors.toList());

            List<InvoiceResponse.LinkedReceiptInfo> linkedReceipts = invoice.getLinkedReceipts() != null
                    ? invoice.getLinkedReceipts().stream()
                    .map(lr -> new InvoiceResponse.LinkedReceiptInfo(
                            lr.getReceiptNumber(),
                            lr.getAmountAllocated()
                    ))
                    .collect(Collectors.toList())
                    : List.of();

            return new InvoiceResponse(
                    invoice.getId(),
                    projectInfo,
                    customerInfo,
                    invoice.getInvoiceNumber(),
                    invoice.getInvoiceDate(),
                    invoice.getDueDate(),
                    invoice.getSubtotal(),
                    invoice.getTotalGst(),
                    invoice.getTotalAmount(),
                    invoice.getAmountReceived(),
                    invoice.getAmountRemaining(),
                    items,
                    invoice.getStatus().name(),
                    linkedReceipts
            );

        }).collect(Collectors.toList());
    }




    public List<InvoiceResponse> getInvoicesByProjectId(String projectId) {
        // Get only invoices for the given projectId
        List<Invoice> invoices = invoiceRepository.findAllByProjectId(projectId);

        System.out.println("invoice : "  + invoices);
        if (invoices.isEmpty()) {
            return List.of(); // Return empty list if none found
        }

        // Get unique customerIds from these invoices
        Set<String> customerIds = invoices.stream()
                .map(Invoice::getCustomerId)
                .collect(Collectors.toSet());

        // Fetch related Project once (should be unique)
        LeadModel project = leadRepository.findByLeadId(projectId)
                .orElse(null);



        // Fetch all related customers
        List<Customer> customers = customerRepository.findAllByCustomerIdIn(customerIds);

        Map<String, Customer> customerMap = customers.stream()
                .collect(Collectors.toMap(Customer::getCustomerId, c -> c));

        // Map each invoice to InvoiceResponse
        return invoices.stream().map(invoice -> {

            Customer customer = customerMap.get(invoice.getCustomerId());

            InvoiceResponse.ProjectInfo projectInfo = (project != null)
                    ? new InvoiceResponse.ProjectInfo(
                    project.getLeadId(),
                    project.getProjectName(),
                    project.getAddress()
            )
                    : null;

            InvoiceResponse.CustomerInfo customerInfo = (customer != null)
                    ? new InvoiceResponse.CustomerInfo(
                    customer.getCustomerId(),
                    customer.getCustomerName()
            )
                    : null;

            List<InvoiceResponse.InvoiceItem> items = invoice.getItems().stream()
                    .map(item -> new InvoiceResponse.InvoiceItem(
                            item.getItemName(),
                            item.getDescription(),
                            item.getHsnOrSac(),
                            item.getQuantity(),
                            item.getUom(),
                            (float) item.getRate(),
                            (float) item.getGstPercentage(),
                            (float) item.getTotal()
                    ))
                    .collect(Collectors.toList());
            List<InvoiceResponse.LinkedReceiptInfo> linkedReceipts = invoice.getLinkedReceipts() != null
                    ? invoice.getLinkedReceipts().stream()
                    .map(lr -> new InvoiceResponse.LinkedReceiptInfo(
                            lr.getReceiptNumber(),
                            lr.getAmountAllocated()
                    ))
                    .collect(Collectors.toList())
                    : List.of();

            return new InvoiceResponse(
                    invoice.getId(),
                    projectInfo,
                    customerInfo,
                    invoice.getInvoiceNumber(),
                    invoice.getInvoiceDate(),
                    invoice.getDueDate(),
                    invoice.getSubtotal(),
                    invoice.getTotalGst(),
                    invoice.getTotalAmount(),
                    invoice.getAmountReceived(),
                    invoice.getAmountRemaining(),
                    items,
                    invoice.getStatus().name(),
                    linkedReceipts
            );

        }).collect(Collectors.toList());
    }

    /**
     * Get the next invoice number for a company without generating it
     * This method is used by the controller to pre-populate the invoice number field
     */
    public String getNextInvoiceNumber(String companyId) {
        try {
            return documentNumberingSettingsService.previewNextInvoiceNumber(companyId);
        } catch (ResourceNotFoundException e) {
            throw new ResourceNotFoundException("Document numbering settings not found for company: " + companyId + ". Please configure document numbering settings first.");
        }
    }

}