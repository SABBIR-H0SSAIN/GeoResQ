package com.example.georesq.common.security;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

@Service
class AccountUserDetailsService implements UserDetailsService {
    private final UserAccountRepository accounts;

    AccountUserDetailsService(UserAccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public UserPrincipal loadUserByUsername(String email) {
        return accounts.findByEmail(UserAccount.normalizeEmail(email)).map(UserPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("Account not found."));
    }
}
