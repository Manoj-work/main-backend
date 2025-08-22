package com.medhir.rest.service.settings;

import com.medhir.rest.exception.DuplicateResourceException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.settings.DocumentNumberingSettingsModel;
import com.medhir.rest.repository.settings.DocumentNumberingSettingsRepository;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class DocumentNumberingSettingsService {

    @Autowired
    private DocumentNumberingSettingsRepository repository;

    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;

    public DocumentNumberingSettingsModel getDocumentNumberingSettingsByCompany(String companyId) {
        return repository.findFirstByCompanyIdOrderByCreatedAtDesc(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Document numbering settings not found for company: " + companyId));
    }

    public DocumentNumberingSettingsModel createDocumentNumberingSettings(DocumentNumberingSettingsModel settings) {
        // Check if settings already exist for the company
        Optional<DocumentNumberingSettingsModel> existingSettings = repository.findFirstByCompanyIdOrderByCreatedAtDesc(settings.getCompanyId());
        if (existingSettings.isPresent()) {
            throw new DuplicateResourceException("Document numbering settings already exist for this company. Use update endpoint to modify.");
        }

        // Validate settings
        validateDocumentNumberingSettings(settings);

        // Set settings ID
        settings.setSettingsId("DNS" + snowflakeIdGenerator.nextId());

        // Initialize current numbers to starting numbers if not set
        if (settings.getInvoiceCurrentNumber() == null) {
            settings.setInvoiceCurrentNumber(settings.getInvoiceStartingNumber());
        }
        if (settings.getPurchaseOrderCurrentNumber() == null) {
            settings.setPurchaseOrderCurrentNumber(settings.getPurchaseOrderStartingNumber());
        }
        if (settings.getReceiptCurrentNumber() == null) {
            settings.setReceiptCurrentNumber(settings.getReceiptStartingNumber());
        }
        // Initialize vendors list if not set
        if (settings.getVendorTag() == null) {
            settings.setVendorTag(new ArrayList<>());
        }

        // Set timestamps
        settings.setCreatedAt(LocalDateTime.now().toString());
        settings.setUpdatedAt(LocalDateTime.now().toString());
        return repository.save(settings);
    }

    public DocumentNumberingSettingsModel updateDocumentNumberingSettings(String companyId, DocumentNumberingSettingsModel settings) {
        // Get existing settings for the company
        DocumentNumberingSettingsModel existingSettings = repository.findFirstByCompanyIdOrderByCreatedAtDesc(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Document numbering settings not found for company: " + companyId));

        // Set the company ID in the settings object
        settings.setCompanyId(companyId);

        // Validate settings
        validateDocumentNumberingSettings(settings);

        // Update fields
        // Invoice
        existingSettings.setInvoicePrefix(settings.getInvoicePrefix());
        boolean invoiceStartingChanged = !Objects.equals(
                existingSettings.getInvoiceStartingNumber(),
                settings.getInvoiceStartingNumber()
        );
        existingSettings.setInvoiceStartingNumber(settings.getInvoiceStartingNumber());
        if (invoiceStartingChanged) {
            // Align current to starting when starting number changes
            existingSettings.setInvoiceCurrentNumber(settings.getInvoiceStartingNumber());
        } else {
            existingSettings.setInvoiceCurrentNumber(settings.getInvoiceCurrentNumber());
        }

        // Purchase Order
        existingSettings.setPurchaseOrderPrefix(settings.getPurchaseOrderPrefix());
        boolean poStartingChanged = !Objects.equals(
                existingSettings.getPurchaseOrderStartingNumber(),
                settings.getPurchaseOrderStartingNumber()
        );
        existingSettings.setPurchaseOrderStartingNumber(settings.getPurchaseOrderStartingNumber());
        if (poStartingChanged) {
            existingSettings.setPurchaseOrderCurrentNumber(settings.getPurchaseOrderStartingNumber());
        } else {
            existingSettings.setPurchaseOrderCurrentNumber(settings.getPurchaseOrderCurrentNumber());
        }

        // Receipt
        existingSettings.setReceiptPrefix(settings.getReceiptPrefix());
        boolean receiptStartingChanged = !Objects.equals(
                existingSettings.getReceiptStartingNumber(),
                settings.getReceiptStartingNumber()
        );
        existingSettings.setReceiptStartingNumber(settings.getReceiptStartingNumber());
        if (receiptStartingChanged) {
            existingSettings.setReceiptCurrentNumber(settings.getReceiptStartingNumber());
        } else {
            existingSettings.setReceiptCurrentNumber(settings.getReceiptCurrentNumber());
        }

        existingSettings.setVendorTag(settings.getVendorTag());
        existingSettings.setUpdatedAt(LocalDateTime.now().toString());

        return repository.save(existingSettings);
    }

    public void deleteDocumentNumberingSettings(String id) {
        DocumentNumberingSettingsModel settings = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document numbering settings not found with id: " + id));
        repository.deleteById(settings.getId());
    }

    /**
     * Create default document numbering settings with optional custom defaults
     */
    public DocumentNumberingSettingsModel createDefaultDocumentNumberingSettings(String companyId, DocumentNumberingSettingsModel customDefaults) {
        // Use custom defaults if provided, otherwise use minimal defaults
        DocumentNumberingSettingsModel defaultSettings = DocumentNumberingSettingsModel.builder()
                .companyId(companyId)
                .invoicePrefix(customDefaults != null && customDefaults.getInvoicePrefix() != null ? 
                    customDefaults.getInvoicePrefix() : "")
                .invoiceStartingNumber(customDefaults != null && customDefaults.getInvoiceStartingNumber() != null ? 
                    customDefaults.getInvoiceStartingNumber() : 1)
                .invoiceCurrentNumber(customDefaults != null && customDefaults.getInvoiceCurrentNumber() != null ? 
                    customDefaults.getInvoiceCurrentNumber() : 1)
                .purchaseOrderPrefix(customDefaults != null && customDefaults.getPurchaseOrderPrefix() != null ? 
                    customDefaults.getPurchaseOrderPrefix() : "")
                .purchaseOrderStartingNumber(customDefaults != null && customDefaults.getPurchaseOrderStartingNumber() != null ? 
                    customDefaults.getPurchaseOrderStartingNumber() : 1)
                .purchaseOrderCurrentNumber(customDefaults != null && customDefaults.getPurchaseOrderCurrentNumber() != null ? 
                    customDefaults.getPurchaseOrderCurrentNumber() : 1)
                .receiptPrefix(customDefaults != null && customDefaults.getReceiptPrefix() != null ? 
                    customDefaults.getReceiptPrefix() : "")
                .receiptStartingNumber(customDefaults != null && customDefaults.getReceiptStartingNumber() != null ? 
                    customDefaults.getReceiptStartingNumber() : 1)
                .receiptCurrentNumber(customDefaults != null && customDefaults.getReceiptCurrentNumber() != null ? 
                    customDefaults.getReceiptCurrentNumber() : 1)
                .build();
        
        return createDocumentNumberingSettings(defaultSettings);
    }

    /**
     * Generate next invoice number and increment the counter
     */
    public synchronized String generateNextInvoiceNumber(String companyId) {
        DocumentNumberingSettingsModel settings = getDocumentNumberingSettingsByCompany(companyId);
        String nextNumber = settings.getNextInvoiceNumber();
        settings.incrementInvoiceNumber();
        settings.setUpdatedAt(LocalDateTime.now().toString());
        repository.save(settings);
        return nextNumber;
    }

    /**
     * Generate next purchase order number and increment the counter
     */
    public synchronized String generateNextPurchaseOrderNumber(String companyId) {
        DocumentNumberingSettingsModel settings = getDocumentNumberingSettingsByCompany(companyId);
        String nextNumber = settings.getNextPurchaseOrderNumber();
        settings.incrementPurchaseOrderNumber();
        settings.setUpdatedAt(LocalDateTime.now().toString());
        repository.save(settings);
        return nextNumber;
    }

    /**
     * Generate next receipt number and increment the counter
     */
    public synchronized String generateNextReceiptNumber(String companyId) {
        DocumentNumberingSettingsModel settings = getDocumentNumberingSettingsByCompany(companyId);
        String nextNumber = settings.getNextReceiptNumber();
        settings.incrementReceiptNumber();
        settings.setUpdatedAt(LocalDateTime.now().toString());
        repository.save(settings);
        return nextNumber;
    }


    public String previewNextInvoiceNumber(String companyId) {
        DocumentNumberingSettingsModel settings = getDocumentNumberingSettingsByCompany(companyId);
        return settings.getNextInvoiceNumber();
    }


    public String previewNextPurchaseOrderNumber(String companyId) {
        DocumentNumberingSettingsModel settings = getDocumentNumberingSettingsByCompany(companyId);
        return settings.getNextPurchaseOrderNumber();
    }


    public String previewNextReceiptNumber(String companyId) {
        DocumentNumberingSettingsModel settings = getDocumentNumberingSettingsByCompany(companyId);
        return settings.getNextReceiptNumber();
    }

    /**
     * Find the next available number for a document type, considering gaps
     */
    public String findNextAvailableNumber(String companyId, String documentType) {
        DocumentNumberingSettingsModel settings = getDocumentNumberingSettingsByCompany(companyId);
        
        // Get all existing numbers for this document type
        List<String> existingNumbers = getExistingNumbers(companyId, documentType);
        
        // Find the next available number
        String nextNumber = findNextAvailableNumberInSequence(settings, documentType, existingNumbers);
        
        return nextNumber;
    }

    /**
     * Get existing numbers for a document type
     */
    private List<String> getExistingNumbers(String companyId, String documentType) {

        return new ArrayList<>();
    }

    /**
     * Find the next available number in sequence, considering gaps
     */
    private String findNextAvailableNumberInSequence(DocumentNumberingSettingsModel settings, String documentType, List<String> existingNumbers) {
        String prefix;
        int currentNumber;
        int startingNumber;
        
        switch (documentType.toLowerCase()) {
            case "invoice":
                prefix = settings.getInvoicePrefix();
                currentNumber = settings.getInvoiceCurrentNumber();
                startingNumber = settings.getInvoiceStartingNumber();
                break;
            case "purchaseorder":
                prefix = settings.getPurchaseOrderPrefix();
                currentNumber = settings.getPurchaseOrderCurrentNumber();
                startingNumber = settings.getPurchaseOrderStartingNumber();
                break;
            case "receipt":
                prefix = settings.getReceiptPrefix();
                currentNumber = settings.getReceiptCurrentNumber();
                startingNumber = settings.getReceiptStartingNumber();
                break;
            default:
                throw new IllegalArgumentException("Invalid document type: " + documentType);
        }
        
        // Find the first gap or use the next number
        for (int i = startingNumber; i <= currentNumber; i++) {
            String numberToCheck = prefix + String.format("%04d", i);
            if (!existingNumbers.contains(numberToCheck)) {
                return numberToCheck;
            }
        }
        
        // If no gaps found, return the next number
        return prefix + String.format("%04d", currentNumber + 1);
    }

//    private void validateDocumentNumberingSettings(DocumentNumberingSettingsModel settings) {
//        // Validate invoice settings
//        if (settings.getInvoicePrefix() == null || settings.getInvoicePrefix().trim().isEmpty()) {
//            throw new IllegalArgumentException("Invoice prefix cannot be empty");
//        }
//        if (settings.getInvoiceStartingNumber() == null || settings.getInvoiceStartingNumber() < 1) {
//            throw new IllegalArgumentException("Invoice starting number must be at least 1");
//        }
//        if (settings.getInvoiceCurrentNumber() == null || settings.getInvoiceCurrentNumber() < 1) {
//            throw new IllegalArgumentException("Invoice current number must be at least 1");
//        }
//
//        // Validate purchase order settings
//        if (settings.getPurchaseOrderPrefix() == null || settings.getPurchaseOrderPrefix().trim().isEmpty()) {
//            throw new IllegalArgumentException("Purchase Order prefix cannot be empty");
//        }
//        if (settings.getPurchaseOrderStartingNumber() == null || settings.getPurchaseOrderStartingNumber() < 1) {
//            throw new IllegalArgumentException("Purchase Order starting number must be at least 1");
//        }
//        if (settings.getPurchaseOrderCurrentNumber() == null || settings.getPurchaseOrderCurrentNumber() < 1) {
//            throw new IllegalArgumentException("Purchase Order current number must be at least 1");
//        }
//
//        // Validate receipt settings
//        if (settings.getReceiptPrefix() == null || settings.getReceiptPrefix().trim().isEmpty()) {
//            throw new IllegalArgumentException("Receipt prefix cannot be empty");
//        }
//        if (settings.getReceiptStartingNumber() == null || settings.getReceiptStartingNumber() < 1) {
//            throw new IllegalArgumentException("Receipt starting number must be at least 1");
//        }
//        if (settings.getReceiptCurrentNumber() == null || settings.getReceiptCurrentNumber() < 1) {
//            throw new IllegalArgumentException("Receipt current number must be at least 1");
//        }
//    }

    private void validateDocumentNumberingSettings(DocumentNumberingSettingsModel settings) {
        validateFields(settings.getInvoicePrefix(), settings.getInvoiceStartingNumber(), settings.getInvoiceCurrentNumber());
        validateFields(settings.getPurchaseOrderPrefix(), settings.getPurchaseOrderStartingNumber(), settings.getPurchaseOrderCurrentNumber());
        validateFields(settings.getReceiptPrefix(), settings.getReceiptStartingNumber(), settings.getReceiptCurrentNumber());
    }

    private void validateFields(String prefix, Integer startingNumber, Integer currentNumber) {
        if (prefix == null || prefix.trim().isEmpty()) {
            throw new IllegalArgumentException("Prefix cannot be empty");
        }
        if (startingNumber == null || startingNumber < 1) {
            throw new IllegalArgumentException("Starting number must be at least 1");
        }
        if (currentNumber == null || currentNumber < 1) {
            throw new IllegalArgumentException("Current number must be at least 1");
        }
    }

    public List<String> getVendorTagsByCompanyId(String companyId) {
        return repository.findFirstByCompanyIdOrderByCreatedAtDesc(companyId)
                .map(DocumentNumberingSettingsModel::getVendorTag)
                .orElse(new ArrayList<>()); // return empty list if not found
    }

    /**
     * Add new vendor tags to existing settings
     */
    public List<String> addVendorTags(String companyId, List<String> newVendorTags) {
        DocumentNumberingSettingsModel settings = getDocumentNumberingSettingsByCompany(companyId);
        List<String> existingTags = settings.getVendorTag();
        
        if (existingTags == null) {
            existingTags = new ArrayList<>();
        }
        
        // Add only unique tags
        for (String tag : newVendorTags) {
            if (tag != null && !tag.trim().isEmpty() && !existingTags.contains(tag.trim())) {
                existingTags.add(tag.trim());
            }
        }
        
        settings.setVendorTag(existingTags);
        settings.setUpdatedAt(LocalDateTime.now().toString());
        
        repository.save(settings);
        return existingTags;
    }

    /**
     * Update vendor tags (replace existing with new ones)
     */
    public List<String> updateVendorTags(String companyId, List<String> newVendorTags) {
        DocumentNumberingSettingsModel settings = getDocumentNumberingSettingsByCompany(companyId);
        
        // Filter out null or empty tags
        List<String> filteredTags = newVendorTags.stream()
                .filter(tag -> tag != null && !tag.trim().isEmpty())
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
        
        settings.setVendorTag(filteredTags);
        settings.setUpdatedAt(LocalDateTime.now().toString());
        
        repository.save(settings);
        return filteredTags;
    }

    /**
     * Remove specific vendor tags
     */
    public List<String> removeVendorTags(String companyId, List<String> tagsToRemove) {
        DocumentNumberingSettingsModel settings = getDocumentNumberingSettingsByCompany(companyId);
        List<String> existingTags = settings.getVendorTag();
        
        if (existingTags == null || existingTags.isEmpty()) {
            return new ArrayList<>();
        }
        
        // Remove specified tags
        existingTags.removeIf(tag -> tagsToRemove.contains(tag));
        
        settings.setVendorTag(existingTags);
        settings.setUpdatedAt(LocalDateTime.now().toString());
        
        repository.save(settings);
        return existingTags;
    }

    /**
     * Delete all vendor tags for a company
     */
    public void deleteAllVendorTags(String companyId) {
        DocumentNumberingSettingsModel settings = getDocumentNumberingSettingsByCompany(companyId);
        settings.setVendorTag(new ArrayList<>());
        settings.setUpdatedAt(LocalDateTime.now().toString());
        
        repository.save(settings);
    }

    /**
     * Check if a specific vendor tag exists for a company
     */
    public boolean vendorTagExists(String companyId, String vendorTag) {
        List<String> existingTags = getVendorTagsByCompanyId(companyId);
        return existingTags.contains(vendorTag);
    }

} 