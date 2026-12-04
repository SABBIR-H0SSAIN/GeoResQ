package com.example.georesq.user;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.example.georesq.common.security.UserPrincipal;

@Controller
class AccountPageController {
    private final AccountProfileService profiles;

    AccountPageController(AccountProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping("/account")
    String account(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        model.addAttribute("account", profiles.currentAccount(principal.accountId()));
        model.addAttribute("rescueTeam", principal.hasRole(RoleName.RESCUE_TEAM));
        model.addAttribute("administrator", principal.hasRole(RoleName.ADMIN));
        return "auth/account";
    }
}
