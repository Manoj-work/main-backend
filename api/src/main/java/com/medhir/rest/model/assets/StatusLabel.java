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
@Document(collection = "asset_status_labels")
public class StatusLabel {
    
    @Id
    private String id;
    
    @Field("statusLabelId")
    private String statusLabelId;
    
    @Field("companyId")
    private String companyId;
    
    @Field("name")
    private String name;
    
    @Field("color")
    private String color = "#6B7280"; // Default hex color
    
    @Field("description")
    private String description;
    
    @Field("isSystemDefault")
    private Boolean isSystemDefault = false;
    
    @Field("isActive")
    private Boolean isActive = true;
    
    @Field("sortOrder")
    private Integer sortOrder = 0;
    
    @Field("createdAt")
    private LocalDateTime createdAt;
    
    @Field("updatedAt")
    private LocalDateTime updatedAt;
    
    @Field("createdBy")
    private String createdBy;
    
    @Field("updatedBy")
    private String updatedBy;
    
    public StatusLabel(String name, String color, String description, String companyId, String createdBy) {
        this.name = name;
        this.color = color != null ? color : "#6B7280";
        this.description = description;
        this.companyId = companyId;
        this.createdBy = createdBy;
        this.isActive = true;
        this.isSystemDefault = false;
        this.sortOrder = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }
} 