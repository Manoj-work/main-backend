package com.medhir.rest.repository.accountantModule;

import com.medhir.rest.model.accountantModule.VendorProfileTag;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface VendorProfileTagRepository extends MongoRepository<VendorProfileTag, String> {
    Optional<VendorProfileTag> findByCompanyId(String companyId);
}
