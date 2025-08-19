package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.CustomForm.CustomFormData;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomFormDataRepository extends MongoRepository<CustomFormData, String> {
    List<CustomFormData> findByFormId(String formId);
    List<CustomFormData> findByAssetId(String assetId);
    Optional<CustomFormData> findByFormIdAndAssetId(String formId, String assetId);
    void deleteByFormId(String formId);
    void deleteByAssetId(String assetId);
} 