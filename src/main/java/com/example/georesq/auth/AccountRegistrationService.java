package com.example.georesq.auth;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.georesq.user.AccountResponse;
import com.example.georesq.user.UserAccountRepository;

@Service
class AccountRegistrationService {
    private final AccountFactory factory;
    private final UserAccountRepository accounts;

    AccountRegistrationService(AccountFactory factory, UserAccountRepository accounts) {
        this.factory = factory;
        this.accounts = accounts;
    }

    AccountResponse register(RegistrationRequest request) {
        try {
            return AccountResponse.from(accounts.saveAndFlush(factory.forRegistration(request)));
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && "uq_users_email".equals(violation.getConstraintName())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email address is already registered.");
            }
            throw exception;
        }
    }
}
