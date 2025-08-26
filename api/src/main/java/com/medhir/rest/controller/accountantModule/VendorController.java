package com.medhir.rest.controller.accountantModule;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medhir.rest.dto.accountantModule.VendorCreditUpdateRequest;
import com.medhir.rest.model.accountantModule.VendorModel;
import com.medhir.rest.model.accountantModule.VendorProfileTag;
import com.medhir.rest.model.settings.DocumentNumberingSettingsModel;
import com.medhir.rest.service.accountantModule.VendorProfileTagService;
import com.medhir.rest.service.accountantModule.VendorService;
import com.medhir.rest.service.settings.DocumentNumberingSettingsService;
import jakarta.validation.Valid;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/vendors")
//@Tag(name = "Vendor API", description = "Endpoints for Vendor operations")
public class VendorController {

    @Autowired
    private VendorService vendorService;

    @Autowired
    private VendorProfileTagService vendorProfileTagService;



//
@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ResponseEntity<Map<String, Object>> createVendor(
        @RequestPart("vendor") String vendorJson,
        @RequestPart(value = "gstDocument", required = false) MultipartFile gstDocument,
        @RequestPart(value = "bankPassbook", required = false) MultipartFile bankPassbook) throws JsonProcessingException {

    ObjectMapper mapper = new ObjectMapper();
    VendorModel vendor = mapper.readValue(vendorJson, VendorModel.class);

    VendorModel savedVendor = vendorService.createVendor(vendor, gstDocument, bankPassbook);

    return ResponseEntity.ok(Map.of(
            "message", "Vendor created successfully!"
            // , "vendor", savedVendor
    ));
}


    @GetMapping
    public ResponseEntity<List<VendorModel>> getAllVendors(@RequestParam(required = false) String companyId) {
        if (companyId != null && !companyId.trim().isEmpty()) {
            // Filter vendors by company ID
            return ResponseEntity.ok(vendorService.getAllVendorsByCompany(companyId));
        } else {
            // Return all vendors without company filter (for backward compatibility)
            return ResponseEntity.ok(vendorService.getAllVendorsWithoutCompanyFilter());
        }
    }

    @GetMapping("/{vendorId}")
    public ResponseEntity<VendorModel> getVendorById(@PathVariable String vendorId) {
        return ResponseEntity.ok(vendorService.getVendorById(vendorId));
    }

    @GetMapping("/company/{companyId}")
    public ResponseEntity<List<VendorModel>> getVendorsByCompanyId(@PathVariable String companyId) {
        return ResponseEntity.ok(vendorService.getVendorsByCompanyId(companyId));
    }

    @PutMapping(value = "/{vendorId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> updateVendor(
            @PathVariable String vendorId,
            @RequestPart("vendor") String vendorJson,
            @RequestPart(value = "gstDocument", required = false) MultipartFile gstDocument,
            @RequestPart(value = "bankPassbook", required = false) MultipartFile bankPassbook)
            throws JsonProcessingException {

        ObjectMapper mapper = new ObjectMapper();
        VendorModel vendor = mapper.readValue(vendorJson, VendorModel.class);

        VendorModel updated = vendorService.updateVendor(vendorId, vendor, gstDocument, bankPassbook);

        return ResponseEntity.ok(Map.of(
                "message", "Vendor updated successfully!"
                // , "vendor", updated
        ));
    }


    @PutMapping("/{vendorId}/credits")
    public ResponseEntity<Map<String, Object>> updateVendorCredits(@PathVariable String vendorId,
                                                                   @Valid @RequestBody VendorCreditUpdateRequest request) {
        VendorModel updated = vendorService.updateVendorCredits(vendorId, request);
        return ResponseEntity.ok(Map.of(
                "message", "Vendor credits updated successfully!",
                "vendorId", vendorId,
                "totalCredit", updated.getTotalCredit()
        ));
    }

    @GetMapping("/{companyId}/vendor-tag")
    public ResponseEntity<List<VendorProfileTag.VendorTag>> getVendorTags(@PathVariable String companyId) {
        List<VendorProfileTag.VendorTag> tags = vendorProfileTagService.getVendorTagsByCompanyId(companyId);
        return ResponseEntity.ok(tags);
    }

}
