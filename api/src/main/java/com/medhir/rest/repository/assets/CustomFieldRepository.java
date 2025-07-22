package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.CustomField;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomFieldRepository extends MongoRepository<CustomField, String> {
    List<CustomField> findByCategoryId(String categoryId);
    Optional<CustomField> findByCategoryIdAndLabel(String categoryId, String label);
    void deleteByCategoryId(String categoryId);
} 