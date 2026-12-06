package com.example.georesq.common.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.georesq.user.Role;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

class AccountAuthenticationTests {
    @Test
    void disabledStoredAccountCannotSignInWithTheCorrectPassword() {
        String email = "disabled@example.test";
        String password = "Test-GeoResQ-42!";
        var passwords = new AccountPasswordEncoder();
        Role role = mock(Role.class);
        given(role.getName()).willReturn(RoleName.CITIZEN);
        var account = new UserAccount("Disabled Citizen", email, null, passwords.encode(password), role);
        ReflectionTestUtils.setField(account, "id", 1L);
        ReflectionTestUtils.setField(account, "enabled", false);
        UserAccountRepository accounts = mock(UserAccountRepository.class);
        given(accounts.findByEmail(email)).willReturn(Optional.of(account));
        var authentication = new SecurityConfiguration().authenticationManager(
                new AccountUserDetailsService(accounts), passwords);

        var credentials = UsernamePasswordAuthenticationToken.unauthenticated(email, password);

        assertThatThrownBy(() -> authentication.authenticate(credentials)).isInstanceOf(DisabledException.class);
    }
}
