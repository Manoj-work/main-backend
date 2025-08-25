package com.medhir.rest.dto.zitadel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserGrantRequest {
    private String projectId;
    private List<String> roleKeys;
}
