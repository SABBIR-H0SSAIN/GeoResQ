package com.example.georesq.auth;

import com.example.georesq.user.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record RegistrationRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(max = 32) String phone,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotNull RoleName role) {
    @Override
    public String toString() {
        return "RegistrationRequest[role=" + role + "]";
    }
}
