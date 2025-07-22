package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomFieldDTO {
    private String id;
    private String categoryId;
    private String label;
    private String type;
    private boolean required;
    private boolean enabled;
} 