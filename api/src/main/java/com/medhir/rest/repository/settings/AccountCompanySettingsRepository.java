package com.medhir.rest.repository.settings;

import com.medhir.rest.model.settings.AccountCompanySettingsModel;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface AccountCompanySettingsRepository extends MongoRepository<AccountCompanySettingsModel,String> {
    Optional<AccountCompanySettingsModel> findByCompanyId(String companyId);

    void deleteByCompanyId(String companyId);
}
