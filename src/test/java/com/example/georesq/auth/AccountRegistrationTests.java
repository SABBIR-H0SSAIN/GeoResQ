package com.example.georesq.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.sql.SQLException;
import java.util.Optional;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.example.georesq.common.security.AccountPasswordEncoder;
import com.example.georesq.user.Role;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.RoleRepository;
import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class AccountRegistrationTests {
    private static final String PASSWORD = "Test-GeoResQ-42!";

    @Mock
    private RoleRepository roles;

    @Mock
    private UserAccountRepository accounts;

    private final AccountPasswordEncoder passwords = new AccountPasswordEncoder();

    @Test
    void registrationHashesThePasswordWithBcrypt() {
        given(roles.findByName(RoleName.CITIZEN)).willReturn(Optional.of(mock(Role.class)));
        AccountFactory factory = new AccountFactory(roles, passwords);

        UserAccount account = factory.forRegistration(registration(RoleName.CITIZEN));

        assertThat(account.getPasswordHash()).startsWith("$2").isNotEqualTo(PASSWORD);
        assertThat(passwords.matches(PASSWORD, account.getPasswordHash())).isTrue();
        assertThat(passwords.matches("incorrect password", account.getPasswordHash())).isFalse();
    }

    @Test
    void citizenRegistrationAssignsOnlyTheCitizenRole() {
        Role citizen = mock(Role.class);
        given(roles.findByName(RoleName.CITIZEN)).willReturn(Optional.of(citizen));
        AccountFactory factory = new AccountFactory(roles, passwords);

        UserAccount account = factory.forRegistration(registration(RoleName.CITIZEN));

        assertThat(account.getRoles()).containsExactly(citizen);
        assertThat(account.getEmail()).isEqualTo("volunteer@example.test");
        assertThat(account.isEnabled()).isTrue();
    }

    @Test
    void publicRegistrationCannotCreateAnAdministrator() {
        AccountRegistrationService service = new AccountRegistrationService(
                new AccountFactory(roles, passwords), accounts);

        assertThatThrownBy(() -> service.register(registration(RoleName.ADMIN)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(roles, accounts);
    }

    @Test
    void registrationReportsTheEmailUniquenessViolationAsAConflict() {
        given(roles.findByName(RoleName.CITIZEN)).willReturn(Optional.of(mock(Role.class)));
        var duplicateEmail = new ConstraintViolationException(
                "duplicate email", new SQLException("unique constraint violation", "23505"), "uq_users_email");
        given(accounts.saveAndFlush(any(UserAccount.class)))
                .willThrow(new DataIntegrityViolationException("duplicate email", duplicateEmail));
        AccountRegistrationService service = new AccountRegistrationService(
                new AccountFactory(roles, passwords), accounts);

        assertThatThrownBy(() -> service.register(registration(RoleName.CITIZEN)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    private static RegistrationRequest registration(RoleName role) {
        return new RegistrationRequest("Volunteer", "Volunteer@Example.test", null, PASSWORD, role);
    }
}
