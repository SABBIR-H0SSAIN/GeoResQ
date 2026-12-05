package com.example.georesq.alert;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.user.UserAccountRepository;

@Service
@Transactional(readOnly = true)
public class DisasterAlertService {
    private final DisasterAlertRepository alerts;
    private final UserAccountRepository accounts;
    private final CachingAlertQueryProxy activeAlertProxy;
    private final Clock clock;

    @Autowired
    public DisasterAlertService(DisasterAlertRepository alerts, UserAccountRepository accounts,
            CachingAlertQueryProxy activeAlertProxy) {
        this(alerts, accounts, activeAlertProxy, Clock.systemUTC());
    }

    DisasterAlertService(DisasterAlertRepository alerts, UserAccountRepository accounts,
            CachingAlertQueryProxy activeAlertProxy, Clock clock) {
        this.alerts = alerts;
        this.accounts = accounts;
        this.activeAlertProxy = activeAlertProxy;
        this.clock = clock;
    }

    public List<AlertResponse> listActivePublicAlerts() {
        return activeAlertProxy.findActiveAlerts();
    }

    public AlertResponse getActivePublicAlert(long id) {
        return alerts.findByIdAndStatus(id, AlertStatus.ACTIVE)
                .map(AlertResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Active disaster alert not found."));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<AlertResponse> listAll() {
        return alerts.findAll(Sort.by(Sort.Direction.DESC, "updatedAt", "id"))
                .stream()
                .map(AlertResponse::from)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public AlertResponse detail(long id) {
        return AlertResponse.from(find(id));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AlertResponse create(UserPrincipal principal, AlertRequest request) {
        DisasterAlert alert = new DisasterAlert(
                accounts.getReferenceById(principal.accountId()),
                request,
                clock.instant());
        return AlertResponse.from(alerts.saveAndFlush(alert));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AlertResponse update(long id, AlertRequest request, Long version) {
        DisasterAlert alert = find(id);
        if (alert.getStatus() == AlertStatus.RESOLVED) {
            throw conflict("Resolved alerts cannot be edited.");
        }
        requireCurrentVersion(alert, version);
        alert.applyDetails(request, clock.instant());
        flush();
        if (alert.getStatus() == AlertStatus.ACTIVE) {
            activeAlertProxy.evict();
        }
        return AlertResponse.from(alert);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AlertResponse publish(long id, Long version) {
        DisasterAlert alert = find(id);
        if (alert.getStatus() != AlertStatus.DRAFT) {
            throw conflict("Only draft alerts can be published.");
        }
        requireCurrentVersion(alert, version);
        alert.publish(clock.instant());
        flush();
        activeAlertProxy.evict();
        return AlertResponse.from(alert);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AlertResponse resolve(long id, Long version) {
        DisasterAlert alert = find(id);
        if (alert.getStatus() != AlertStatus.ACTIVE) {
            throw conflict("Only active alerts can be resolved.");
        }
        requireCurrentVersion(alert, version);
        alert.resolve(clock.instant());
        flush();
        activeAlertProxy.evict();
        return AlertResponse.from(alert);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(long id) {
        DisasterAlert alert = find(id);
        boolean wasActive = alert.getStatus() == AlertStatus.ACTIVE;
        alerts.delete(alert);
        flush();
        if (wasActive) {
            activeAlertProxy.evict();
        }
    }

    private DisasterAlert find(long id) {
        return alerts.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Disaster alert not found."));
    }

    private void requireCurrentVersion(DisasterAlert alert, Long version) {
        if (version != null && !Objects.equals(version, alert.getVersion())) {
            throw conflict("This alert changed. Reload the latest details before saving.");
        }
    }

    private void flush() {
        try {
            alerts.flush();
        } catch (OptimisticLockingFailureException exception) {
            throw conflict("This alert changed. Reload the latest details and try again.");
        }
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
