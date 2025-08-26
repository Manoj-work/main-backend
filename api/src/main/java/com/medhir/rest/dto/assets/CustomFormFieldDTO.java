package com.medhir.rest.dto.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomFormFieldDTO {
    private String id;
    
    @JsonProperty("name") // Map fieldName to name for frontend compatibility
    private String fieldName;
    
    @JsonProperty("type") // Map fieldType to type for frontend compatibility
    private String fieldType;
    
    @JsonProperty("label") // Map fieldLabel to label for frontend compatibility
    private String fieldLabel;
    
    @JsonProperty("required") // Map isRequired to required for frontend compatibility
    private boolean isRequired;
    
    @JsonProperty("defaultValue")
    private String defaultValue;
    
    @JsonProperty("placeholder")
    private String placeholder; // Added placeholder field for frontend compatibility
    
    @JsonProperty("order") // Map fieldOrder to order for frontend compatibility
    private int fieldOrder;
    
    @JsonProperty("active") // Map isActive to active for frontend compatibility
    private boolean isActive;
    
    @JsonProperty("dropdownOptions")
    private List<String> dropdownOptions; // Store dropdown options
} 