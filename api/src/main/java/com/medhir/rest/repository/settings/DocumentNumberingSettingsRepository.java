package com.medhir.rest.repository.settings;

import com.medhir.rest.model.settings.DocumentNumberingSettingsModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DocumentNumberingSettingsRepository extends MongoRepository<DocumentNumberingSettingsModel, String> {
    Optional<DocumentNumberingSettingsModel> findFirstByCompanyIdOrderByCreatedAtDesc(String companyId);
} 