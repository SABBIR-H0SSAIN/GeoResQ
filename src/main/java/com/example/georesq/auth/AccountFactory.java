package com.example.georesq.auth;

import java.util.EnumSet;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.example.georesq.common.security.AccountPasswordEncoder;
import com.example.georesq.user.Role;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.RoleRepository;
import com.example.georesq.user.UserAccount;

@Component
class AccountFactory {
    private static final Set<RoleName> PUBLIC_ROLES = EnumSet.of(RoleName.CITIZEN, RoleName.RESCUE_TEAM);
    private final RoleRepository roles;
    private final PasswordEncoder passwords;

    AccountFactory(RoleRepository roles, PasswordEncoder passwords) {
        this.roles = roles;
        this.passwords = passwords;
    }

    UserAccount forRegistration(RegistrationRequest request) {
        if (!PUBLIC_ROLES.contains(request.role())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose CITIZEN or RESCUE_TEAM.");
        }
        if (!isValidPassword(request.password())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must contain at least 8 characters and fit within 72 UTF-8 bytes.");
        }
        return create(request.fullName(), request.email(), request.phone(), request.password(), request.role());
    }

    UserAccount forAdministrator(String email, String password) {
        return create("GeoResQ Administrator", email, null, password, RoleName.ADMIN);
    }

    static boolean isValidPassword(String password) {
        return password != null && password.length() >= 8 && !password.isBlank()
                && AccountPasswordEncoder.fitsBcrypt(password);
    }

    private UserAccount create(String name, String email, String phone, String password, RoleName roleName) {
        Role role = roles.findByName(roleName).orElseThrow(
                () -> new IllegalStateException("Missing account role " + roleName));
        return new UserAccount(name, email, phone, passwords.encode(password), role);
    }
}
