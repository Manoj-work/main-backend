package com.medhir.rest.dto.accountantModule;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CustomerCreateDTO {
    
    @NotBlank(message = "Client name is required")
    private String customerName;
    private String projectId;
    private String companyName;
    private String companyId;
    
    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;
    
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9]{10}$", message = "Phone number should be 10 digits")
    private String contactNumber;
    
    private String address;
    private String gst;
    
    private AddressDetails addressDetails;
    
    private String leadId; // Optional: Link to Lead if customer comes from a Lead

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