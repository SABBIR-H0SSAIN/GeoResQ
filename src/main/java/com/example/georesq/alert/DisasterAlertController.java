package com.example.georesq.alert;

import java.util.List;

import jakarta.validation.Valid;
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

import com.example.georesq.common.security.UserPrincipal;

@RestController
@RequestMapping("/api/v1")
class DisasterAlertController {
    private final DisasterAlertService alerts;

    DisasterAlertController(DisasterAlertService alerts) {
        this.alerts = alerts;
    }

    @GetMapping("/public/alerts")
    List<AlertResponse> listActivePublic() {
        return alerts.listActivePublicAlerts();
    }

    @GetMapping("/public/alerts/{id}")
    AlertResponse detailActivePublic(@PathVariable long id) {
        return alerts.getActivePublicAlert(id);
    }

    @GetMapping("/alerts")
    List<AlertResponse> listAll() {
        return alerts.listAll();
    }

    @GetMapping("/alerts/{id}")
    AlertResponse detail(@PathVariable long id) {
        return alerts.detail(id);
    }

    @PostMapping("/alerts")
    @ResponseStatus(HttpStatus.CREATED)
    AlertResponse create(@Valid @RequestBody AlertRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return alerts.create(principal, request);
    }

    @PutMapping("/alerts/{id}")
    AlertResponse update(@PathVariable long id, @Valid @RequestBody AlertRequest request,
            @RequestParam(required = false) @PositiveOrZero Long version) {
        return alerts.update(id, request, version);
    }

    @PatchMapping("/alerts/{id}/publish")
    AlertResponse publish(@PathVariable long id,
            @RequestParam(required = false) @PositiveOrZero Long version) {
        return alerts.publish(id, version);
    }

    @PatchMapping("/alerts/{id}/resolve")
    AlertResponse resolve(@PathVariable long id,
            @RequestParam(required = false) @PositiveOrZero Long version) {
        return alerts.resolve(id, version);
    }

    @DeleteMapping("/alerts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        alerts.delete(id);
    }
}
