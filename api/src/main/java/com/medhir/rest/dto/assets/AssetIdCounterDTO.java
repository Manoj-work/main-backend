package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssetIdCounterDTO {
    
    private String id;
    
    private String counterId;
    
    private String categoryId;
    
    private String subCategoryId;
    
    private Integer currentNumber;
    
    private String lastGeneratedId;
} 