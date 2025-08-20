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
@Document(collection = "customFields")
public class CustomField {
    
    @Id
    private String id;
    
    @Field("categoryId")
    private String categoryId;
    
    @Field("label")
    private String label;
    
    @Field("type")
    private String type;
    
    @Field("required")
    private boolean required;
    
    @Field("enabled")
    private boolean enabled;

    @Field("createdAt")
    private LocalDateTime createdAt;

    @Field("updatedAt")
    private LocalDateTime updatedAt;

    @Field("createdBy")
    private String createdBy;

    @Field("updatedBy")
    private String updatedBy;
    
    public CustomField(String categoryId, String label, String type, boolean required, boolean enabled) {
        this.categoryId = categoryId;
        this.label = label;
        this.type = type;
        this.required = required;
        this.enabled = enabled;
    }
} 