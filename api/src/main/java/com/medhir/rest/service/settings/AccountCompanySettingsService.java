package com.medhir.rest.service.settings;

import com.medhir.rest.model.settings.AccountCompanySettingsModel;
import com.medhir.rest.repository.settings.AccountCompanySettingsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class AccountCompanySettingsService {

    @Autowired
    private AccountCompanySettingsRepository repository;

    public AccountCompanySettingsModel createOrAddBankAccounts(
            String companyId, List<AccountCompanySettingsModel.BankAccount> newAccounts) {

        AccountCompanySettingsModel model = repository.findByCompanyId(companyId)
                .orElseGet(() -> AccountCompanySettingsModel.builder()
                        .companyId(companyId)
                        .bankAccounts(new ArrayList<>())
                        .build());

        if (model.getBankAccounts() == null) {
            model.setBankAccounts(new ArrayList<>());
        }

        model.getBankAccounts().addAll(newAccounts);

        return repository.save(model);
    }




    public Optional<AccountCompanySettingsModel> getBankAccountsByCompanyId(String companyId) {
        return repository.findByCompanyId(companyId);
    }

    public void deleteBankAccountsByCompanyId(String companyId) {
        repository.deleteByCompanyId(companyId);
    }

    // Delete a bank account by account number (optional helper)
    public Optional<AccountCompanySettingsModel> deleteBankAccountByAccountNumber(String companyId, String accountNumber) {
        Optional<AccountCompanySettingsModel> optional = repository.findByCompanyId(companyId);
        if (optional.isPresent()) {
            AccountCompanySettingsModel model = optional.get();
            model.getBankAccounts().removeIf(acc -> acc.getAccountNumber().equals(accountNumber));
            return Optional.of(repository.save(model));
        }
        return Optional.empty();
    }
//    public Optional<AccountCompanySettingsModel> updateBankAccount(String companyId, String accountNumber, AccountCompanySettingsModel.BankAccount updatedAccount) {
//        Optional<AccountCompanySettingsModel> optional = repository.findByCompanyId(companyId);
//        if (optional.isPresent()) {
//            AccountCompanySettingsModel model = optional.get();
//            List<AccountCompanySettingsModel.BankAccount> accounts = model.getBankAccounts();
//
//            boolean updated = false;
//            for (int i = 0; i < accounts.size(); i++) {
//                AccountCompanySettingsModel.BankAccount acc = accounts.get(i);
//                if (acc.getAccountNumber().equals(accountNumber)) {
//                    accounts.set(i, updatedAccount);
//                    updated = true;
//                    break;
//                }
//            }
//
//            if (!updated) {
//                return Optional.empty(); // account number not found
//            }
//
//            AccountCompanySettingsModel saved = repository.save(model);
//            return Optional.of(saved);
//        }
//        return Optional.empty(); // companyId not found
//    }
public Optional<AccountCompanySettingsModel> updateBankAccount(
        String companyId, String accountNumber, AccountCompanySettingsModel.BankAccount updatedAccount) {

    return repository.findByCompanyId(companyId).map(model -> {
        List<AccountCompanySettingsModel.BankAccount> accounts = model.getBankAccounts();

        for (int i = 0; i < accounts.size(); i++) {
            AccountCompanySettingsModel.BankAccount acc = accounts.get(i);
            if (acc.getAccountNumber().equals(accountNumber)) {
                // Replace the bank account object with the updated one (different acc number allowed)
                accounts.set(i, updatedAccount);
                repository.save(model);
                return model;
            }
        }

        return null; // old account not found
    });
}

}


