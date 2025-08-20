package com.medhir.rest.dto.accountantModule;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CustomerResponse {
    
    private String customerId;
    private String companyId;
    private String customerName;
    private String companyName;
    private String email;
    private String gst;
    private String contactNumber;
    private String address;
    private AddressDetails addressDetails;
    private String leadId; // Reference to the Lead this customer came from
    private String projectId;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AddressDetails {
        private String address;
        private String city;
        private String state;
    }
} 