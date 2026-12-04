package com.example.georesq.auth;

import jakarta.validation.Validator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

@Component
class AdministratorSeeder implements ApplicationRunner {
    private final UserAccountRepository accounts;
    private final AccountFactory factory;
    private final Validator validator;
    private final String configuredEmail;
    private final String password;

    AdministratorSeeder(UserAccountRepository accounts, AccountFactory factory, Validator validator,
            @Value("${ADMIN_EMAIL:}") String configuredEmail, @Value("${ADMIN_PASSWORD:}") String password) {
        this.accounts = accounts;
        this.factory = factory;
        this.validator = validator;
        this.configuredEmail = configuredEmail;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (configuredEmail.isEmpty() && password.isEmpty()) {
            return;
        }

        String email = UserAccount.normalizeEmail(configuredEmail);
        if (email.isEmpty() || email.length() > 254
                || !validator.validateValue(RegistrationRequest.class, "email", email).isEmpty()
                || !AccountFactory.isValidPassword(password)) {
            throw new IllegalStateException("Set a valid ADMIN_EMAIL and ADMIN_PASSWORD to seed the administrator.");
        }

        if (configuredAdministratorExists(email)) {
            return;
        }

        try {
            accounts.saveAndFlush(factory.forAdministrator(email, password));
        } catch (DataIntegrityViolationException exception) {
            // A simultaneous startup may have created the same administrator.
            if (!configuredAdministratorExists(email)) {
                throw exception;
            }
        }
    }

    private boolean configuredAdministratorExists(String email) {
        return accounts.findByEmail(email).map(account -> {
            if (account.getRoles().stream().noneMatch(role -> role.getName() == RoleName.ADMIN)) {
                throw new IllegalStateException("ADMIN_EMAIL belongs to an existing non-admin account.");
            }
            return true;
        }).orElse(false);
    }
}
