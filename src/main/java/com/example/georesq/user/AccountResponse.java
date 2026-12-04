package com.example.georesq.user;

import java.util.List;

public record AccountResponse(long id, String fullName, String email, String phone, boolean enabled,
                              List<RoleName> roles) {
    public static AccountResponse from(UserAccount account) {
        List<RoleName> roles = account.getRoles().stream().map(Role::getName).sorted().toList();
        return new AccountResponse(account.getId(), account.getFullName(), account.getEmail(),
                account.getPhone(), account.isEnabled(), roles);
    }
}
