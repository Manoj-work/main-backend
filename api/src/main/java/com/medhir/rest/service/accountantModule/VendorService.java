package com.medhir.rest.service.accountantModule;
import com.medhir.rest.dto.accountantModule.VendorCreditUpdateRequest;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.exception.BadRequestException;
import com.medhir.rest.model.accountantModule.VendorModel;
import com.medhir.rest.model.accountantModule.VendorProfileTag;
import com.medhir.rest.model.settings.DocumentNumberingSettingsModel;
import com.medhir.rest.repository.accountantModule.VendorProfileTagRepository;
import com.medhir.rest.repository.accountantModule.VendorRepository;
import com.medhir.rest.repository.settings.DocumentNumberingSettingsRepository;
import com.medhir.rest.service.company.CompanyService;
import com.medhir.rest.utils.MinioService;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

 
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class VendorService {

    @Autowired
    private VendorRepository vendorRepository;
    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;
    @Autowired
    private CompanyService companyService;
    @Autowired
    private MinioService minioService;

    @Autowired
    private VendorProfileTagRepository vendorProfileTagRepository;

    @Autowired
    private DocumentNumberingSettingsRepository documentNumberingSettingsRepository;

    private static final Pattern GSTIN_PATTERN = Pattern.compile("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[0-9A-Z]{1}[Z]{1}[0-9A-Z]{1}$");

    private void validateGstin(String gstin) {
        if (gstin != null && !gstin.trim().isEmpty()) {
            if (!GSTIN_PATTERN.matcher(gstin).matches()) {
                throw new IllegalArgumentException("Invalid GST format. Must be a 15-character alphanumeric GSTIN.");
            }
        }
    }

//
public VendorModel createVendor(VendorModel vendor, MultipartFile gstDocument, MultipartFile bankPassbook) {
    // Check if company exists
    companyService.getCompanyById(vendor.getCompanyId())
            .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + vendor.getCompanyId()));

    // Validate GSTIN if needed
    validateGstin(vendor.getGstin());

    vendor.setVendorId("VID" + snowflakeIdGenerator.nextId());
    if (vendor.getVendorTag() != null && !vendor.getVendorTag().isEmpty()) {
        vendor.setVendorTag(vendor.getVendorTag());
    }

    // Upload GST Document
    if (gstDocument != null && !gstDocument.isEmpty()) {
        String gstDocUrl = minioService.uploadVendorAttachment(gstDocument, vendor.getVendorId() + "_GST");
        vendor.setGstDocumentUrl(gstDocUrl);
    }

    // Upload Bank Passbook
    if (bankPassbook != null && !bankPassbook.isEmpty()) {
        String bankPassbookUrl = minioService.uploadVendorAttachment(bankPassbook, vendor.getVendorId() + "_BANK");
        vendor.setBankPassbookUrl(bankPassbookUrl);
    }

    return vendorRepository.save(vendor);
}

    public VendorModel updateVendor(String vendorId, VendorModel updatedVendor, MultipartFile gstDocument, MultipartFile bankPassbook) {
        VendorModel existingVendor = vendorRepository.findByVendorId(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor with ID " + vendorId + " not found"));

        // Company check
        if (updatedVendor.getCompanyId() != null && !updatedVendor.getCompanyId().equals(existingVendor.getCompanyId())) {
            companyService.getCompanyById(updatedVendor.getCompanyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + updatedVendor.getCompanyId()));
        }

        // Validate GSTIN if provided
        validateGstin(updatedVendor.getGstin());

        // Update fields (only if not null)
        if (updatedVendor.getCompanyId() != null) existingVendor.setCompanyId(updatedVendor.getCompanyId());
        if (updatedVendor.getVendorName() != null) existingVendor.setVendorName(updatedVendor.getVendorName());
        if (updatedVendor.getGstin() != null) existingVendor.setGstin(updatedVendor.getGstin());
        if (updatedVendor.getPan() != null) existingVendor.setPan(updatedVendor.getPan());
        if (updatedVendor.getTaxTreatment() != null) existingVendor.setTaxTreatment(updatedVendor.getTaxTreatment());
        if (updatedVendor.getContactName() != null) existingVendor.setContactName(updatedVendor.getContactName());
        if (updatedVendor.getAddressLine1() != null) existingVendor.setAddressLine1(updatedVendor.getAddressLine1());
        if (updatedVendor.getAddressLine2() != null) existingVendor.setAddressLine2(updatedVendor.getAddressLine2());
        if (updatedVendor.getCity() != null) existingVendor.setCity(updatedVendor.getCity());
        if (updatedVendor.getState() != null) existingVendor.setState(updatedVendor.getState());
        if (updatedVendor.getPinCode() != null) existingVendor.setPinCode(updatedVendor.getPinCode());
        if (updatedVendor.getPhone() != null) existingVendor.setPhone(updatedVendor.getPhone());
        if (updatedVendor.getMobile() != null) existingVendor.setMobile(updatedVendor.getMobile());
        if (updatedVendor.getEmail() != null) existingVendor.setEmail(updatedVendor.getEmail());
        if (updatedVendor.getBankDetails() != null) existingVendor.setBankDetails(updatedVendor.getBankDetails());
//        if (updatedVendor.getVendorTag() != null) existingVendor.setVendorTag(updatedVendor.getVendorTag());
        if (updatedVendor.getVendorTag() != null && !updatedVendor.getVendorTag().isEmpty()) {
            existingVendor.setVendorTag(updatedVendor.getVendorTag());
        }
        if( updatedVendor.getTdsPercentage()!= null) existingVendor.setTdsPercentage(updatedVendor.getTdsPercentage());
//         Handle GST document update
        if (gstDocument != null && !gstDocument.isEmpty()) {
            String gstUrl = minioService.uploadVendorAttachment(gstDocument, existingVendor.getVendorId() + "_GST");
            existingVendor.setGstDocumentUrl(gstUrl);
        }

        // Handle Bank Passbook update
        if (bankPassbook != null && !bankPassbook.isEmpty()) {
            String bankUrl = minioService.uploadVendorAttachment(bankPassbook, existingVendor.getVendorId() + "_BANK");
            existingVendor.setBankPassbookUrl(bankUrl);
        }

        return vendorRepository.save(existingVendor);
    }


    public List<VendorModel> getAllVendors() {
        return vendorRepository.findAll();
    }

    public List<VendorModel> getAllVendorsByCompany(String companyId) {
        if (companyId == null || companyId.trim().isEmpty()) {
            throw new BadRequestException("Company ID is required");
        }
        
        // Check if company exists
        companyService.getCompanyById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));
        
        // Return vendors filtered by company ID
        return vendorRepository.findByCompanyId(companyId);
    }

    public List<VendorModel> getAllVendorsWithoutCompanyFilter() {
        return vendorRepository.findAll();
    }

    public VendorModel getVendorById(String vendorId) {
        return vendorRepository.findByVendorId(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor with ID " + vendorId + " not found"));
    }

    public List<VendorModel> getVendorsByCompanyId(String companyId) {
        // Check if company exists
        companyService.getCompanyById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));
        
        // Use the repository method instead of fetching all vendors
        return vendorRepository.findByCompanyId(companyId);
    }

    public VendorModel updateVendorCredits(String vendorId, VendorCreditUpdateRequest request) {
        VendorModel existingVendor = vendorRepository.findByVendorId(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor with ID " + vendorId + " not found"));

        // Convert DTO to model
        List<VendorModel.VendorCredit> vendorCredits = null;
        if (request.getVendorCredits() != null) {
            vendorCredits = request.getVendorCredits().stream()
                    .map(dto -> new VendorModel.VendorCredit(
                            dto.getCreditAmount(),
                            dto.getCreditDate(),
                            dto.getCreditDescription()
                    ))
                    .toList();
        }

        // Update vendor credits
        existingVendor.setVendorCredits(vendorCredits);

        // Calculate total credit if vendor credits are not null
        if (vendorCredits != null && !vendorCredits.isEmpty()) {
            Float totalCredit = vendorCredits.stream()
                    .map(credit -> {
                        try {
                            return Float.parseFloat(credit.getCreditAmount());
                        } catch (NumberFormatException e) {
                            return 0f;
                        }
                    })
                    .reduce(0f, Float::sum);
            existingVendor.setTotalCredit(totalCredit);
        } else {
            // Set total credit to null if vendor credits is null or empty
            existingVendor.setTotalCredit(null);
        }



        return vendorRepository.save(existingVendor);
    }

    public VendorModel updateVendorCreditsFromPayment(VendorModel vendor) {
        return vendorRepository.save(vendor);
    }

    public VendorCreditInfo getVendorCreditInfo(String vendorId) {
        VendorModel vendor = getVendorById(vendorId);
        return VendorCreditInfo.builder()
                .vendorId(vendor.getVendorId())
                .vendorName(vendor.getVendorName())
                .totalCredit(vendor.getTotalCredit())
                .availableCredit(vendor.getTotalCredit() != null ? vendor.getTotalCredit() : 0f)
                .build();
    }




    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VendorCreditInfo {
        private String vendorId;
        private String vendorName;
        private Float totalCredit;
        private Float availableCredit;
    }
}