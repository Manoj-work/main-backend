package com.medhir.rest.controller.settings;

import com.medhir.rest.model.settings.AccountCompanySettingsModel;
import com.medhir.rest.service.settings.AccountCompanySettingsService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/bank-accounts")
public class AccountCompanySettingsController {

    @Autowired
    private AccountCompanySettingsService service;


    @PostMapping("/{companyId}/accounts")
    public ResponseEntity<AccountCompanySettingsModel> createOrAddBankAccounts(
            @PathVariable String companyId,
            @Valid @RequestBody List<AccountCompanySettingsModel.BankAccount> bankAccounts) {
        AccountCompanySettingsModel result = service.createOrAddBankAccounts(companyId, bankAccounts);
        return ResponseEntity.ok(result);
    }


    // Get bank accounts list by company ID
    @GetMapping("/{companyId}")
    public ResponseEntity<AccountCompanySettingsModel> getBankAccountsByCompanyId(@PathVariable String companyId) {
        Optional<AccountCompanySettingsModel> optional = service.getBankAccountsByCompanyId(companyId);
        return optional.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Delete all bank accounts for a company
    @DeleteMapping("/{companyId}")
    public ResponseEntity<Void> deleteBankAccountsByCompanyId(@PathVariable String companyId) {
        service.deleteBankAccountsByCompanyId(companyId);
        return ResponseEntity.noContent().build();
    }


    // Delete a single bank account by account number
    @DeleteMapping("/{companyId}/delete/{accountNumber}")
    public ResponseEntity<AccountCompanySettingsModel> deleteBankAccount(
            @PathVariable String companyId,
            @PathVariable String accountNumber) {
        Optional<AccountCompanySettingsModel> updated = service.deleteBankAccountByAccountNumber(companyId, accountNumber);
        return updated.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }
//    @PutMapping("/{companyId}/update/{accountNumber}")
//    public ResponseEntity<AccountCompanySettingsModel> updateBankAccount(
//            @PathVariable String companyId,
//            @PathVariable String accountNumber,
//            @Valid @RequestBody AccountCompanySettingsModel.BankAccount updatedAccount) {
//
//        Optional<AccountCompanySettingsModel> updated = service.updateBankAccount(companyId, accountNumber, updatedAccount);
//
//        return updated
//                .map(ResponseEntity::ok)
//                .orElseGet(() -> ResponseEntity.notFound().build());
//    }
@PutMapping("/{companyId}/update/{accountNumber}")
public ResponseEntity<AccountCompanySettingsModel> updateBankAccount(
        @PathVariable String companyId,
        @PathVariable String accountNumber,
        @Valid @RequestBody AccountCompanySettingsModel.BankAccount updatedAccount) {

    Optional<AccountCompanySettingsModel> updated = service.updateBankAccount(companyId, accountNumber, updatedAccount);
    return updated.map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
}

}
