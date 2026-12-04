package com.example.georesq.auth;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
class AuthPagesController {
    private static final String REGISTER_VIEW = "auth/register";
    private final AccountRegistrationService registration;

    AuthPagesController(AccountRegistrationService registration) {
        this.registration = registration;
    }

    @GetMapping("/login")
    String login() {
        return "auth/login";
    }

    @GetMapping("/register")
    String registerPage(Model model) {
        model.addAttribute("registration", new RegistrationRequest("", "", "", "", null));
        return REGISTER_VIEW;
    }

    @PostMapping("/register")
    String register(@Valid @ModelAttribute("registration") RegistrationRequest request,
            BindingResult validation, Model model, HttpServletResponse response) {
        if (validation.hasErrors()) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            return REGISTER_VIEW;
        }

        try {
            registration.register(request);
        } catch (ResponseStatusException exception) {
            if (!exception.getStatusCode().is4xxClientError()) {
                throw exception;
            }
            response.setStatus(exception.getStatusCode().value());
            model.addAttribute("registrationError", exception.getReason());
            return REGISTER_VIEW;
        }

        return "redirect:/login?registered";
    }
}
