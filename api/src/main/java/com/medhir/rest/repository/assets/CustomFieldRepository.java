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

    /**
     * Find custom fields by category IDs
     * @param categoryIds List of category IDs
     * @return List of custom fields for the specified categories
     */
    List<CustomField> findByCategoryIdIn(List<String> categoryIds);
} 