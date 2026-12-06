package com.example.georesq.team;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.georesq.common.security.UserPrincipal;

@Controller
class TeamPagesController {
    private static final String PROFILE = "teams/profile";
    private static final String EDITOR = "teams/editor";
    private static final String GO_TO_PROFILE = "redirect:/teams/me";
    private final RescueTeamService teams;

    TeamPagesController(RescueTeamService teams) {
        this.teams = teams;
    }

    @GetMapping({"/teams", "/teams/me"})
    String profile(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        model.addAttribute("team", teams.mine(principal).orElse(null));
        return PROFILE;
    }

    @GetMapping("/teams/register")
    String registrationForm(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        if (teams.mine(principal).isPresent()) {
            return GO_TO_PROFILE;
        }
        model.addAttribute("teamProfile", new TeamProfile("", "", null, null));
        return EDITOR;
    }

    @PostMapping("/teams/register")
    String register(@AuthenticationPrincipal UserPrincipal principal,
            @Valid @ModelAttribute("teamProfile") TeamProfile profile, BindingResult validation,
            Model model, HttpServletResponse response, RedirectAttributes flash) {
        if (validation.hasErrors()) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            return EDITOR;
        }

        try {
            teams.register(principal, profile);
        } catch (ResponseStatusException exception) {
            return profileConflict(exception, model, response);
        }
        flash.addFlashAttribute("success", "Your team profile was submitted for review.");
        return GO_TO_PROFILE;
    }

    @GetMapping("/teams/{id}/edit")
    String editForm(@PathVariable long id, @AuthenticationPrincipal UserPrincipal principal, Model model) {
        TeamResponse team = teams.detail(id, principal);
        model.addAttribute("team", team);
        model.addAttribute("editVersion", team.version());
        model.addAttribute("teamProfile", TeamProfile.from(team));
        return EDITOR;
    }

    @PostMapping("/teams/{id}/edit")
    String update(@PathVariable long id, @RequestParam long version, @AuthenticationPrincipal UserPrincipal principal,
            @Valid @ModelAttribute("teamProfile") TeamProfile profile, BindingResult validation,
            Model model, HttpServletResponse response, RedirectAttributes flash) {
        TeamResponse current = teams.detail(id, principal);
        model.addAttribute("team", current);
        model.addAttribute("editVersion", version);
        if (validation.hasErrors()) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            return EDITOR;
        }

        TeamResponse updated;
        try {
            updated = teams.update(id, principal, profile, version);
        } catch (ResponseStatusException exception) {
            return profileConflict(exception, model, response);
        }
        String message = current.verification() == TeamVerification.REJECTED
                && updated.verification() == TeamVerification.PENDING
                        ? "Your updated profile was resubmitted for review."
                        : "Team profile updated.";
        flash.addFlashAttribute("success", message);
        return GO_TO_PROFILE;
    }

    @PostMapping("/teams/{id}/availability")
    String availability(@PathVariable long id, @RequestParam TeamAvailability availability,
            @AuthenticationPrincipal UserPrincipal principal, RedirectAttributes flash) {
        try {
            teams.availability(id, principal, availability);
            flash.addFlashAttribute("success", "Team availability updated.");
        } catch (ResponseStatusException exception) {
            flash.addFlashAttribute("feedback", conflictMessage(exception));
        }
        return GO_TO_PROFILE;
    }

    @PostMapping("/teams/{id}/withdraw")
    String withdraw(@PathVariable long id, @AuthenticationPrincipal UserPrincipal principal, RedirectAttributes flash) {
        try {
            teams.withdraw(id, principal);
            flash.addFlashAttribute("success", "Team profile withdrawn.");
        } catch (ResponseStatusException exception) {
            flash.addFlashAttribute("feedback", conflictMessage(exception));
        }
        return GO_TO_PROFILE;
    }

    private String profileConflict(ResponseStatusException exception, Model model,
            HttpServletResponse response) {
        model.addAttribute("feedback", conflictMessage(exception));
        response.setStatus(HttpStatus.CONFLICT.value());
        return EDITOR;
    }

    private String conflictMessage(ResponseStatusException exception) {
        if (exception.getStatusCode() != HttpStatus.CONFLICT) {
            throw exception;
        }
        return exception.getReason();
    }
}
