package com.example.georesq.alert;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CachingAlertQueryProxyTests {
    @Mock
    private ActiveAlertQuery delegate;

    @Test
    void cachesActiveAlertsUntilEvictedOrExpired() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-05T03:00:00Z"));
        AlertResponse alert = new AlertResponse(
                1L, 7L, "Flood Warning", DisasterType.FLOOD, AlertSeverity.HIGH,
                "Stay away from riverbanks.", ZoneType.CIRCLE,
                new BigDecimal("22.845641"), new BigDecimal("89.540328"),
                1200.0, 400.0, AlertStatus.ACTIVE,
                clock.instant(), null, clock.instant(), clock.instant(), 0L);

        given(delegate.findActiveAlerts()).willReturn(List.of(alert));
        CachingAlertQueryProxy proxy = new CachingAlertQueryProxy(delegate, clock, Duration.ofSeconds(30));

        assertThat(proxy.findActiveAlerts()).containsExactly(alert);
        clock.advance(Duration.ofSeconds(10));
        assertThat(proxy.findActiveAlerts()).containsExactly(alert);
        verify(delegate, times(1)).findActiveAlerts();

        proxy.evict();
        assertThat(proxy.findActiveAlerts()).containsExactly(alert);
        verify(delegate, times(2)).findActiveAlerts();

        clock.advance(Duration.ofSeconds(31));
        assertThat(proxy.findActiveAlerts()).containsExactly(alert);
        verify(delegate, times(3)).findActiveAlerts();
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant initial) {
            this.current = initial;
        }

        private void advance(Duration duration) {
            current = current.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }
}
