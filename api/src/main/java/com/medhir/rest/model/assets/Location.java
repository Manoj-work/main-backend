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
@Document(collection = "asset_locations")
public class Location {
    
    @Id
    private String id;
    
    @Field("locationId")
    private String locationId;
    
    @Field("companyId")
    private String companyId;
    
    @Field("name")
    private String name;
    
    @Field("isActive")
    private Boolean isActive = true;
    
    @Field("createdBy")
    private String createdBy;
    
    @Field("updatedBy")
    private String updatedBy;
    
    public Location(String name, String companyId, String createdBy) {
        this.name = name;
        this.companyId = companyId;
        this.createdBy = createdBy;
        this.isActive = true;
    }
} 