package com.medhir.rest.dto.assets;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomFormDataDTO {
    private String id;
    private String formId;
    private String assetId;
    private Map<String, Object> fieldData;
    private Map<String, String> fileData;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @JsonAnySetter
    public void captureUnknownField(String key, Object value) {
        if (this.fieldData == null) {
            this.fieldData = new java.util.HashMap<>();
        }
        this.fieldData.put(key, value);
    }
}