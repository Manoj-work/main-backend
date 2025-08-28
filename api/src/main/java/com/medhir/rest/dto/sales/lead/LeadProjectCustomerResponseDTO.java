package com.medhir.rest.dto.sales.lead;

import com.medhir.rest.dto.accountantModule.CustomerResponse;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LeadProjectCustomerResponseDTO {

    //    private String LeadId;
    private String projectId;
    private String projectName;
    private String customerId;
    private String customerName;
    private String address;
    private String gst;
    private String email;


}



