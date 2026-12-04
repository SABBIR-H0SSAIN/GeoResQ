package com.example.georesq.team;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.georesq.common.security.UserPrincipal;

@Controller
@RequestMapping("/admin/teams")
class AdminTeamPagesController {
    private final RescueTeamService teams;

    AdminTeamPagesController(RescueTeamService teams) {
        this.teams = teams;
    }

    @GetMapping
    String list(@AuthenticationPrincipal UserPrincipal principal, Model model) {
        model.addAttribute("teams", teams.list(principal));
        return "admin/team-list";
    }

    @GetMapping("/{id}")
    String detail(@PathVariable long id, @AuthenticationPrincipal UserPrincipal principal, Model model) {
        model.addAttribute("team", teams.detail(id, principal));
        return "admin/team-review";
    }

    @PostMapping("/{id}/verification")
    String verify(@PathVariable long id, @RequestParam TeamVerification verification, @RequestParam long version,
            RedirectAttributes flash) {
        try {
            teams.review(id, verification, version);
            flash.addFlashAttribute("success", "Review decision saved.");
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() != HttpStatus.CONFLICT) {
                throw exception;
            }
            flash.addFlashAttribute("feedback", exception.getReason());
        }
        return "redirect:/admin/teams/" + id;
    }
}
