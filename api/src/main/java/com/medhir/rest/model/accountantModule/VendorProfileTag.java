package com.medhir.rest.model.accountantModule;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "vendorProfileTags")
public class VendorProfileTag {

    @Id
    private String vendorId;     // Unique vendor profile ID
    private String companyId;
    private List<VendorTag> vendorTags;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VendorTag {
        private String id;      // Snowflake-generated unique ID
        private String tagName;
    }
}