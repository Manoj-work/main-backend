package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.Category;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CategoryRepository extends MongoRepository<Category, String> {
    Optional<Category> findByCategoryId(String categoryId);
    void deleteByCategoryId(String categoryId);
} 