package com.medhir.rest.service.accountantModule;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.accountantModule.VendorProfileTag;
import com.medhir.rest.repository.accountantModule.VendorProfileTagRepository;
import com.medhir.rest.service.company.CompanyService;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class VendorProfileTagService {

    @Autowired
    private  VendorProfileTagRepository vendorProfileTagRepository;

    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;

    @Autowired
    private CompanyService companyService;

    public VendorProfileTag.VendorTag addVendorTag(String companyId, String tagName) {
        companyService.getCompanyById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));

        VendorProfileTag vendorProfileTag = vendorProfileTagRepository.findByCompanyId(companyId)
                .orElse(new VendorProfileTag());
        vendorProfileTag.setCompanyId(companyId);

        if (vendorProfileTag.getVendorTags() == null) {
            vendorProfileTag.setVendorTags(new ArrayList<>());
        }

        String tagId = "VTAG" + snowflakeIdGenerator.nextId();
        VendorProfileTag.VendorTag newTag = new VendorProfileTag.VendorTag(tagId, tagName);

        vendorProfileTag.getVendorTags().add(newTag);
        vendorProfileTagRepository.save(vendorProfileTag);

        return newTag;
    }

    public List<VendorProfileTag.VendorTag> getVendorTagsByCompanyId(String companyId) {
        return vendorProfileTagRepository.findByCompanyId(companyId)
                .map(VendorProfileTag::getVendorTags)
                .orElse(new ArrayList<>());
    }

    public VendorProfileTag.VendorTag editVendorTag(String companyId, String tagId, String newTagName) {
        VendorProfileTag vendorProfileTag = vendorProfileTagRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));

        Optional<VendorProfileTag.VendorTag> tagOpt = vendorProfileTag.getVendorTags()
                .stream()
                .filter(t -> t.getTagId().equals(tagId))
                .findFirst();

        if (tagOpt.isEmpty()) {
            throw new ResourceNotFoundException("Vendor Tag not found with ID: " + tagId);
        }

        VendorProfileTag.VendorTag tag = tagOpt.get();
        tag.setTagName(newTagName);

        vendorProfileTagRepository.save(vendorProfileTag);

        return tag;
    }



    public void deleteVendorTag(String companyId, String tagId) {
        VendorProfileTag vendorProfileTag = vendorProfileTagRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));

        boolean removed = vendorProfileTag.getVendorTags().removeIf(t -> t.getTagId().equals(tagId));

        if (!removed) {
            throw new ResourceNotFoundException("Vendor Tag not found with ID: " + tagId);
        }

        vendorProfileTagRepository.save(vendorProfileTag);
    }

    public VendorProfileTag.VendorTag getVendorTagById(String companyId, String tagId) {
        VendorProfileTag vendorProfileTag = vendorProfileTagRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));

        return vendorProfileTag.getVendorTags()
                .stream()
                .filter(tag -> tag.getTagId().equals(tagId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Vendor Tag not found with ID: " + tagId));
    }

}
