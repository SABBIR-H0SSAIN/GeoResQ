package com.example.georesq.team;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.georesq.common.security.UserPrincipal;

@RestController
@RequestMapping("/api/v1/teams")
class RescueTeamController {
    private final RescueTeamService teams;

    RescueTeamController(RescueTeamService teams) {
        this.teams = teams;
    }

    @GetMapping
    List<TeamResponse> list(@AuthenticationPrincipal UserPrincipal principal) {
        return teams.list(principal);
    }

    @GetMapping("/me")
    TeamResponse mine(@AuthenticationPrincipal UserPrincipal principal) {
        return teams.mine(principal).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Register your rescue team first."));
    }

    @GetMapping("/{id}")
    TeamResponse detail(@PathVariable long id, @AuthenticationPrincipal UserPrincipal principal) {
        return teams.detail(id, principal);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    TeamResponse register(@Valid @RequestBody TeamProfile profile, @AuthenticationPrincipal UserPrincipal principal) {
        return teams.register(principal, profile);
    }

    @PutMapping("/{id}")
    TeamResponse update(@PathVariable long id, @Valid @RequestBody TeamProfile profile,
            @RequestParam(required = false) @PositiveOrZero Long version,
            @AuthenticationPrincipal UserPrincipal principal) {
        return teams.update(id, principal, profile, version);
    }

    @PatchMapping("/{id}/availability")
    TeamResponse availability(@PathVariable long id, @Valid @RequestBody AvailabilityUpdate update,
            @AuthenticationPrincipal UserPrincipal principal) {
        return teams.availability(id, principal, update.availability());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void withdraw(@PathVariable long id, @AuthenticationPrincipal UserPrincipal principal) {
        teams.withdraw(id, principal);
    }

    @PatchMapping("/{id}/verification")
    TeamResponse verify(@PathVariable long id, @Valid @RequestBody VerificationUpdate update) {
        return teams.review(id, update.verification(), update.version());
    }

    record AvailabilityUpdate(@NotNull TeamAvailability availability) {
    }

    record VerificationUpdate(@NotNull TeamVerification verification, @PositiveOrZero Long version) {
    }
}
