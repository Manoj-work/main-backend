package com.medhir.rest.controller.accountantModule;
import com.medhir.rest.model.accountantModule.VendorProfileTag;
import com.medhir.rest.service.accountantModule.VendorProfileTagService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vendorProfileTags")
@RequiredArgsConstructor
public class VendorProfileTagController {

     @Autowired
    private VendorProfileTagService vendorProfileTagService;

    @PostMapping("/{companyId}")
    public ResponseEntity<VendorProfileTag.VendorTag> addVendorTag(
            @PathVariable String companyId,
            @RequestParam String tagName) {
        VendorProfileTag.VendorTag createdTag = vendorProfileTagService.addVendorTag(companyId, tagName);
        return ResponseEntity.ok(createdTag);
    }

    @GetMapping("/{companyId}")
    public ResponseEntity<List<VendorProfileTag.VendorTag>> getVendorTags(@PathVariable String companyId) {
        List<VendorProfileTag.VendorTag> tags = vendorProfileTagService.getVendorTagsByCompanyId(companyId);
        return ResponseEntity.ok(tags);
    }

    @PutMapping("/{companyId}/{tagId}")
    public ResponseEntity<VendorProfileTag.VendorTag> editVendorTag(
            @PathVariable String companyId,
            @PathVariable String tagId,
            @RequestParam String tagName) {
        VendorProfileTag.VendorTag updatedTag = vendorProfileTagService.editVendorTag(companyId, tagId, tagName);
        return ResponseEntity.ok(updatedTag);
    }




    @DeleteMapping("/{companyId}/{tagId}")
    public ResponseEntity<Void> deleteVendorTag(
            @PathVariable String companyId,
            @PathVariable String tagId) {
        vendorProfileTagService.deleteVendorTag(companyId, tagId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{companyId}/tags/{tagId}")
    public ResponseEntity<VendorProfileTag.VendorTag> getVendorTagById(
            @PathVariable String companyId,
            @PathVariable String tagId) {
        VendorProfileTag.VendorTag tag = vendorProfileTagService.getVendorTagById(companyId, tagId);
        return ResponseEntity.ok(tag);
    }

}
