package com.example.georesq.common.security;

import java.io.Serial;
import java.util.List;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;

public final class UserPrincipal implements UserDetails, CredentialsContainer {
    @Serial
    private static final long serialVersionUID = 1L;

    private final long accountId;
    private final String email;
    private final boolean enabled;
    private final List<SimpleGrantedAuthority> authorities;
    private transient String passwordHash;

    public UserPrincipal(UserAccount account) {
        this.accountId = account.getId();
        this.email = account.getEmail();
        this.enabled = account.isEnabled();
        this.authorities = account.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName().name()))
                .toList();
        this.passwordHash = account.getPasswordHash();
    }

    public long accountId() {
        return accountId;
    }

    public boolean hasRole(RoleName role) {
        return authorities.contains(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public List<SimpleGrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }
}
