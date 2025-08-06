package com.medhir.rest.model.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "asset_id_counters")
public class AssetIdCounter {
    
    @Id
    private String id;
    
    @Field("counterId")
    private String counterId;
    
    @Field("categoryId")
    private String categoryId;
    
    @Field("subCategoryId")
    private String subCategoryId;
    
    @Field("currentNumber")
    private Integer currentNumber = 1;
    
    @Field("lastGeneratedId")
    private String lastGeneratedId;
    
    @Field("lastGeneratedAt")
    private LocalDateTime lastGeneratedAt;
    
    public AssetIdCounter(String categoryId, String subCategoryId, Integer startNumber) {
        this.categoryId = categoryId;
        this.subCategoryId = subCategoryId;
        this.currentNumber = startNumber != null ? startNumber : 1;
        this.lastGeneratedAt = LocalDateTime.now();
    }
} 