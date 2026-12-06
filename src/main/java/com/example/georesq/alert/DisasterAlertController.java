package com.example.georesq.alert;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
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
    private final NearbyAlertService nearbyAlerts;
    private final IpLocationService ipLocations;

    DisasterAlertController(DisasterAlertService alerts, NearbyAlertService nearbyAlerts,
            IpLocationService ipLocations) {
        this.alerts = alerts;
        this.nearbyAlerts = nearbyAlerts;
        this.ipLocations = ipLocations;
    }

    @GetMapping("/public/alerts")
    List<AlertResponse> listActivePublic() {
        return alerts.listActivePublicAlerts();
    }

    @GetMapping("/public/alerts/nearby")
    NearbyCheckResponse nearbyPublic(
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            HttpServletRequest request) {
        if (lat != null && lng != null) {
            return new NearbyCheckResponse("COORDINATES", lat, lng, nearbyAlerts.findNearby(lat, lng));
        }
        if (lat != null || lng != null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Provide both lat and lng, or omit both for IP lookup.");
        }
        return ipLocations.locate(request)
                .map(coords -> new NearbyCheckResponse(
                        "IP",
                        coords.latitude(),
                        coords.longitude(),
                        nearbyAlerts.findNearby(coords.latitude(), coords.longitude())))
                .orElseGet(() -> new NearbyCheckResponse("UNAVAILABLE", null, null, List.of()));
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
