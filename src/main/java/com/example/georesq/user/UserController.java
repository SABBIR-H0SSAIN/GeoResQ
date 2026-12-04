package com.example.georesq.user;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.example.georesq.common.security.UserPrincipal;

@RestController
class UserController {
    private final AccountProfileService profiles;

    UserController(AccountProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping("/api/v1/users/me")
    AccountResponse currentAccount(@AuthenticationPrincipal UserPrincipal principal) {
        return profiles.currentAccount(principal.accountId());
    }

    @PutMapping("/api/v1/users/me")
    AccountResponse updateCurrentAccount(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ProfileUpdate update) {
        return profiles.updateProfile(principal.accountId(), update.fullName(), update.phone());
    }

    @GetMapping("/api/v1/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AccountResponse> listAccounts() {
        return profiles.listAccounts();
    }

    record ProfileUpdate(@NotBlank @Size(max = 120) String fullName, @Size(max = 32) String phone) {
    }
}
