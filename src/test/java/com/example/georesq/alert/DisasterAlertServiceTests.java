package com.example.georesq.alert;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class DisasterAlertServiceTests {
    private static final long ALERT_ID = 101L;
    private static final long ADMIN_ID = 7L;
    private static final Instant NOW = Instant.parse("2026-12-05T03:00:00Z");
    private static final AlertRequest REQUEST = new AlertRequest(
            "Khulna Riverbank Flood Warning",
            DisasterType.FLOOD,
            AlertSeverity.HIGH,
            "Move to higher ground and avoid low-lying roads.",
            ZoneType.CIRCLE,
            new BigDecimal("22.845641"),
            new BigDecimal("89.540328"),
            1500.0,
            500.0);

    @Mock
    private DisasterAlertRepository alerts;

    @Mock
    private UserAccountRepository accounts;

    @Mock
    private CachingAlertQueryProxy activeAlertProxy;

    @Mock
    private UserAccount admin;

    @Mock
    private UserPrincipal principal;

    private DisasterAlertService service;

    @BeforeEach
    void setUp() {
        service = new DisasterAlertService(alerts, accounts, activeAlertProxy, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createStoresDraftAlertWithGeographicZoneAndCreator() {
        given(principal.accountId()).willReturn(ADMIN_ID);
        given(admin.getId()).willReturn(ADMIN_ID);
        given(accounts.getReferenceById(ADMIN_ID)).willReturn(admin);
        given(alerts.saveAndFlush(any(DisasterAlert.class)))
                .willAnswer(invocation -> persisted(invocation.getArgument(0)));

        AlertResponse created = service.create(principal, REQUEST);

        assertThat(created.id()).isEqualTo(ALERT_ID);
        assertThat(created.creatorId()).isEqualTo(ADMIN_ID);
        assertThat(created.status()).isEqualTo(AlertStatus.DRAFT);
        assertThat(created.zoneType()).isEqualTo(ZoneType.CIRCLE);
        assertThat(created.radiusMeters()).isEqualTo(1500.0);
        assertThat(created.warningBufferMeters()).isEqualTo(500.0);
        verify(activeAlertProxy, never()).evict();
    }

    @Test
    void publishAndResolveFollowLifecycleAndEvictCache() {
        given(admin.getId()).willReturn(ADMIN_ID);
        DisasterAlert draft = persisted(new DisasterAlert(admin, REQUEST, NOW));
        given(alerts.findById(ALERT_ID)).willReturn(Optional.of(draft));

        AlertResponse published = service.publish(ALERT_ID, 0L);
        assertThat(published.status()).isEqualTo(AlertStatus.ACTIVE);
        assertThat(published.publishedAt()).isEqualTo(NOW);

        AlertResponse resolved = service.resolve(ALERT_ID, 0L);
        assertThat(resolved.status()).isEqualTo(AlertStatus.RESOLVED);
        assertThat(resolved.resolvedAt()).isEqualTo(NOW);

        verify(activeAlertProxy, org.mockito.Mockito.times(2)).evict();
    }

    @Test
    void resolvedAlertCannotBeEditedOrRepublished() {
        DisasterAlert resolved = persisted(new DisasterAlert(admin, REQUEST, NOW));
        resolved.publish(NOW);
        resolved.resolve(NOW);
        given(alerts.findById(ALERT_ID)).willReturn(Optional.of(resolved));

        assertThatThrownBy(() -> service.update(ALERT_ID, REQUEST, 0L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));

        assertThatThrownBy(() -> service.publish(ALERT_ID, 0L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));

        verify(alerts, never()).flush();
    }

    @Test
    void staleVersionRejectsUpdateWithConflict() {
        DisasterAlert draft = persisted(new DisasterAlert(admin, REQUEST, NOW));
        given(alerts.findById(ALERT_ID)).willReturn(Optional.of(draft));

        assertThatThrownBy(() -> service.update(ALERT_ID, REQUEST, 99L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(alerts, never()).flush();
    }

    @Test
    void updatingActiveAlertEvictsCacheWhileDraftUpdateDoesNot() {
        given(admin.getId()).willReturn(ADMIN_ID);
        DisasterAlert draft = persisted(new DisasterAlert(admin, REQUEST, NOW));
        given(alerts.findById(ALERT_ID)).willReturn(Optional.of(draft));

        service.update(ALERT_ID, REQUEST, 0L);
        verify(activeAlertProxy, never()).evict();

        draft.publish(NOW);
        service.update(ALERT_ID, REQUEST, 0L);
        verify(activeAlertProxy).evict();
    }

    @Test
    void deletingActiveAlertEvictsCacheWhileDraftDeleteDoesNot() {
        DisasterAlert draft = persisted(new DisasterAlert(admin, REQUEST, NOW));
        given(alerts.findById(ALERT_ID)).willReturn(Optional.of(draft));

        service.delete(ALERT_ID);
        verify(activeAlertProxy, never()).evict();

        draft.publish(NOW);
        service.delete(ALERT_ID);
        verify(activeAlertProxy).evict();
    }

    @Test
    void missingOrNonActivePublicAlertThrowsNotFound() {
        given(alerts.findByIdAndStatus(ALERT_ID, AlertStatus.ACTIVE)).willReturn(Optional.empty());
        assertThatThrownBy(() -> service.getActivePublicAlert(ALERT_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));

        given(alerts.findById(ALERT_ID)).willReturn(Optional.empty());
        assertThatThrownBy(() -> service.detail(ALERT_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    private static DisasterAlert persisted(DisasterAlert alert) {
        ReflectionTestUtils.setField(alert, "id", ALERT_ID);
        ReflectionTestUtils.setField(alert, "version", 0L);
        return alert;
    }
}
