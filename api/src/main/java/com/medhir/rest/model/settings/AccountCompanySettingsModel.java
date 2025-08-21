package com.medhir.rest.model.settings;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "account_company_settings")
public class AccountCompanySettingsModel {

    @Id
    @JsonIgnore
    private String id;

    @NotBlank(message = "Company ID cannot be empty")
    private String companyId;

    // List of bank accounts under this company
    private List<BankAccount> bankAccounts = new ArrayList<>();

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class BankAccount {
        @NotBlank(message = "Account holder name cannot be blank")
        @Size(min = 2, max = 100, message = "Account holder name must be between 2 and 100 characters")
        @Pattern(regexp = "^[a-zA-Z .']+$", message = "Account holder name contains invalid characters")
        private String accountHolderName;

        @NotBlank(message = "Branch name cannot be blank")
        @Size(min = 2, max = 50, message = "Branch name must be between 2 and 50 characters")
        @Pattern(regexp = "^[a-zA-Z0-9 .-]+$", message = "Branch name contains invalid characters")
        private String branchName;

        @NotBlank(message = "Bank name cannot be blank")
        @Size(min = 2, max = 100, message = "Bank name must be between 2 and 100 characters")
        @Pattern(regexp = "^[a-zA-Z0-9 &.-]+$", message = "Bank name contains invalid characters")
        private String bankName;

        @NotBlank(message = "Account number cannot be blank")
        @Size(min = 9, max = 18, message = "Account number must be between 9 and 18 digits")
        @Pattern(regexp = "^[0-9]+$", message = "Account number must contain only digits")
        private String accountNumber;

        @NotBlank(message = "IFSC code cannot be blank")
        @Pattern(regexp = "^[A-Z]{4}0[A-Z0-9]{6}$", message = "Invalid IFSC code format")
        private String ifscCode;

        private String upiId;
    }
}
