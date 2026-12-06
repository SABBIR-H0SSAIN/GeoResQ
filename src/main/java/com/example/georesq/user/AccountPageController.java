package com.example.georesq.user;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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
        return "auth/account";
    }

    @GetMapping("/account/edit")
    String edit(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        AccountResponse account = profiles.currentAccount(principal.accountId());
        model.addAttribute("profile", new UserController.ProfileUpdate(account.fullName(), account.phone()));
        return "auth/account-editor";
    }

    @PostMapping("/account/edit")
    String update(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @ModelAttribute("profile") UserController.ProfileUpdate profile,
            BindingResult validation, HttpServletResponse response, RedirectAttributes flash) {
        if (validation.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return "auth/account-editor";
        }
        profiles.updateProfile(principal.accountId(), profile.fullName(), profile.phone());
        flash.addFlashAttribute("success", "Account details updated.");
        return "redirect:/account";
    }

    @GetMapping("/admin/users")
    String listUsers(Model model) {
        model.addAttribute("accounts", profiles.listAccounts());
        return "admin/user-list";
    }
}
