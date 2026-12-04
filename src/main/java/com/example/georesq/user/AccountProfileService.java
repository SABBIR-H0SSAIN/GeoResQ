package com.example.georesq.user;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
class AccountProfileService {
    private final UserAccountRepository accounts;

    AccountProfileService(UserAccountRepository accounts) {
        this.accounts = accounts;
    }

    public AccountResponse currentAccount(long id) {
        return AccountResponse.from(findAccount(id));
    }

    @Transactional
    public AccountResponse updateProfile(long id, String name, String phone) {
        UserAccount account = findAccount(id);
        account.updateProfile(name, phone);
        return AccountResponse.from(account);
    }

    public List<AccountResponse> listAccounts() {
        return accounts.findAll(Sort.by("id")).stream().map(AccountResponse::from).toList();
    }

    private UserAccount findAccount(long id) {
        return accounts.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
    }
}
