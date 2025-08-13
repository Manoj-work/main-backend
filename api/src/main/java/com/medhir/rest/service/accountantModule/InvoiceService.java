package com.medhir.rest.service.accountantModule;

import com.medhir.rest.dto.accountantModule.invoice.InvoiceCreateDTO;
import com.medhir.rest.dto.accountantModule.invoice.InvoiceResponse;
import com.medhir.rest.exception.DuplicateResourceException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.mapper.accountantModule.InvoiceMapper;
import com.medhir.rest.model.accountantModule.Customer;
import com.medhir.rest.model.accountantModule.Invoice;
import com.medhir.rest.model.accountantModule.Receipt;
import com.medhir.rest.model.sales.LeadModel;
import com.medhir.rest.repository.accountantModule.CustomerRepository;
import com.medhir.rest.repository.accountantModule.InvoiceRepository;
import com.medhir.rest.repository.accountantModule.ReceiptRepository;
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
    private final LeadRepository leadRepository;

    private final InvoiceRepository invoiceRepository;
    private final InvoiceMapper invoiceMapper;
    private final CustomerRepository customerRepository;
    private final ReceiptRepository receiptRepository;
    private final DocumentNumberingSettingsService documentNumberingSettingsService;

    /**
     * Create Invoice with companyId
     */
    @Transactional
    public Invoice createInvoice(InvoiceCreateDTO dto) {

        if (dto.getCompanyId() == null || dto.getCompanyId().trim().isEmpty()) {
            throw new IllegalArgumentException("Company ID is required for invoice creation.");
        }

        // Generate invoice number if not provided
        String invoiceNumber = dto.getInvoiceNumber();
        if (invoiceNumber == null || invoiceNumber.trim().isEmpty()) {
            try {
                invoiceNumber = documentNumberingSettingsService.generateNextInvoiceNumber(dto.getCompanyId());
            } catch (ResourceNotFoundException e) {
                throw new ResourceNotFoundException("Document numbering settings not found for company: " + dto.getCompanyId() + ". Please configure document numbering settings first.");
            }
        }

        // Check duplicate invoice number *within company*
        if (invoiceRepository.existsByInvoiceNumberAndCompanyId(invoiceNumber, dto.getCompanyId())) {
            throw new DuplicateResourceException("Invoice number already exists in this company: " + invoiceNumber);
        }

        // Map DTO to Invoice entity
        Invoice invoice = invoiceMapper.toInvoice(dto);

        // Set generated invoice number and companyId
        invoice.setInvoiceNumber(invoiceNumber);
        invoice.setCompanyId(dto.getCompanyId());

        // Allocate linked receipts if provided
        Float totalAllocated = 0F;

        if (dto.getLinkedReceipts() != null && !dto.getLinkedReceipts().isEmpty()) {
            for (InvoiceCreateDTO.LinkedReceiptDTO linked : dto.getLinkedReceipts()) {

                // Fetch the receipt - company wise
                Receipt receipt = receiptRepository.findByReceiptNumberAndCompanyId(linked.getReceiptNumber(), dto.getCompanyId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Receipt not found in this company: " + linked.getReceiptNumber()
                        ));

                // Calculate available amount
                Float receiptAllocated = receipt.getAllocatedAmount() != null ? receipt.getAllocatedAmount() : 0f;
                Float receiptAvailable = receipt.getAmountReceived() - receiptAllocated;

                if (linked.getAmountAllocated() > receiptAvailable) {
                    throw new IllegalArgumentException(
                            "Cannot allocate " + linked.getAmountAllocated() + " from receipt "
                                    + linked.getReceiptNumber() + ". Available: " + receiptAvailable);
                }

                // Link receipt to invoice
                receipt.getLinkedInvoices().add(
                        Receipt.LinkedInvoice.builder()
                                .invoiceNumber(invoiceNumber)
                                .amountAllocated(linked.getAmountAllocated())
                                .build()
                );

                // Update receipt allocation
                receipt.setAllocatedAmount(receiptAllocated + linked.getAmountAllocated());
                receiptRepository.save(receipt);

                // Add linked receipt to invoice
                invoice.getLinkedReceipts().add(
                        Invoice.LinkedReceipt.builder()
                                .receiptNumber(linked.getReceiptNumber())
                                .amountAllocated(linked.getAmountAllocated())
                                .build()
                );

                totalAllocated += linked.getAmountAllocated();
            }
        }

        // Set payment details & status
        invoice.setAmountReceived(totalAllocated);
        Float amountRemaining = invoice.getTotalAmount() - totalAllocated;

        if (amountRemaining <= 0) {
            invoice.setStatus(Invoice.Status.PAID);
        } else if (totalAllocated > 0) {
            invoice.setStatus(Invoice.Status.PARTIALLYPAID);
        } else {
            invoice.setStatus(Invoice.Status.PENDING);
        }

        return invoiceRepository.save(invoice);
    }

    /**
     * Get invoice by number for a specific company
     */
    public InvoiceResponse getInvoiceByNumber(String invoiceNumber, String companyId) {
        Invoice invoice = invoiceRepository.findByInvoiceNumberAndCompanyId(invoiceNumber, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with number: " + invoiceNumber + " in company: " + companyId));

        // Fetch related project & customer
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

    /**
     * Get all invoices for a company
     */
    public List<InvoiceResponse> getAllInvoices(String companyId) {
        List<Invoice> invoices = invoiceRepository.findAllByCompanyId(companyId);

        Set<String> leadIds = invoices.stream()
                .map(Invoice::getProjectId)
                .collect(Collectors.toSet());

        Set<String> customerIds = invoices.stream()
                .map(Invoice::getCustomerId)
                .collect(Collectors.toSet());

        List<LeadModel> projects = leadRepository.findAllByLeadIdIn(leadIds);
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
                    project.getLeadId(),
                    project.getProjectName(),
                    project.getAddress()
            ) : null;

            InvoiceResponse.CustomerInfo customerInfo = (customer != null)
                    ? new InvoiceResponse.CustomerInfo(
                    customer.getCustomerId(),
                    customer.getCustomerName()
            ) : null;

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
     * Get invoices by project id for a specific company
     */
    public List<InvoiceResponse> getInvoicesByProjectId(String projectId, String companyId) {
        List<Invoice> invoices = invoiceRepository.findAllByProjectIdAndCompanyId(projectId, companyId);

        if (invoices.isEmpty()) {
            return List.of();
        }

        Set<String> customerIds = invoices.stream()
                .map(Invoice::getCustomerId)
                .collect(Collectors.toSet());

        LeadModel project = leadRepository.findByLeadId(projectId).orElse(null);
        List<Customer> customers = customerRepository.findAllByCustomerIdIn(customerIds);

        Map<String, Customer> customerMap = customers.stream()
                .collect(Collectors.toMap(Customer::getCustomerId, c -> c));

        return invoices.stream().map(invoice -> {
            Customer customer = customerMap.get(invoice.getCustomerId());

            InvoiceResponse.ProjectInfo projectInfo = (project != null)
                    ? new InvoiceResponse.ProjectInfo(
                    project.getLeadId(),
                    project.getProjectName(),
                    project.getAddress()
            ) : null;

            InvoiceResponse.CustomerInfo customerInfo = (customer != null)
                    ? new InvoiceResponse.CustomerInfo(
                    customer.getCustomerId(),
                    customer.getCustomerName()
            ) : null;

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
     * Preview the next invoice number per company
     */
    public String getNextInvoiceNumber(String companyId) {
        try {
            return documentNumberingSettingsService.previewNextInvoiceNumber(companyId);
        } catch (ResourceNotFoundException e) {
            throw new ResourceNotFoundException("Document numbering settings not found for company: " + companyId + ". Please configure document numbering settings first.");
        }
    }
}
