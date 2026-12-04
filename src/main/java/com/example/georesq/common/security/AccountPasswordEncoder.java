package com.example.georesq.common.security;

import java.nio.charset.StandardCharsets;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public final class AccountPasswordEncoder extends BCryptPasswordEncoder {
    public static boolean fitsBcrypt(String password) {
        return password.indexOf(0) < 0 && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    protected boolean matchesNonNull(String rawPassword, String encodedPassword) {
        return fitsBcrypt(rawPassword) && super.matchesNonNull(rawPassword, encodedPassword);
    }
}
