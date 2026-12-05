package com.example.georesq.alert;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NearbyAlertServiceTests {
    @Mock
    private CachingAlertQueryProxy activeAlertProxy;

    private NearbyAlertService service;

    @BeforeEach
    void setUp() {
        service = new NearbyAlertService(
                activeAlertProxy,
                List.of(new CircleProximityStrategy(), new SquareProximityStrategy()));
    }

    @Test
    void circleStrategyClassifiesInsideNearbyAndOutside() {
        AlertResponse circle = alert(1L, ZoneType.CIRCLE, 1000.0, 500.0);
        given(activeAlertProxy.findActiveAlerts()).willReturn(List.of(circle));

        // At center -> INSIDE
        List<NearbyAlertResponse> inside = service.findNearby(23.8103, 90.4125);
        assertThat(inside).hasSize(1);
        assertThat(inside.get(0).proximityBand()).isEqualTo(ProximityBand.INSIDE);

        // ~1,200 m north (0.0108 deg lat) -> NEARBY
        List<NearbyAlertResponse> nearby = service.findNearby(23.8211, 90.4125);
        assertThat(nearby).hasSize(1);
        assertThat(nearby.get(0).proximityBand()).isEqualTo(ProximityBand.NEARBY);

        // ~3,000 m north -> OUTSIDE (excluded)
        assertThat(service.findNearby(23.8373, 90.4125)).isEmpty();
    }

    @Test
    void squareStrategyClassifiesInsideNearbyAndOutside() {
        AlertResponse square = alert(2L, ZoneType.SQUARE, 1000.0, 500.0);
        given(activeAlertProxy.findActiveAlerts()).willReturn(List.of(square));

        // ~800 m north and ~800 m east -> inside square half-width 1000m -> INSIDE
        List<NearbyAlertResponse> inside = service.findNearby(23.8175, 90.4203);
        assertThat(inside).hasSize(1);
        assertThat(inside.get(0).proximityBand()).isEqualTo(ProximityBand.INSIDE);

        // ~1,250 m north -> NEARBY
        List<NearbyAlertResponse> nearby = service.findNearby(23.8215, 90.4125);
        assertThat(nearby).hasSize(1);
        assertThat(nearby.get(0).proximityBand()).isEqualTo(ProximityBand.NEARBY);

        // ~2,500 m north -> OUTSIDE
        assertThat(service.findNearby(23.8328, 90.4125)).isEmpty();
    }

    private static AlertResponse alert(long id, ZoneType zoneType, double radiusMeters, double bufferMeters) {
        Instant now = Instant.parse("2026-12-05T04:00:00Z");
        return new AlertResponse(
                id, 1L, "Test Alert", DisasterType.FLOOD, AlertSeverity.HIGH,
                "Move to safe shelter.", zoneType,
                new BigDecimal("23.810300"), new BigDecimal("90.412500"),
                radiusMeters, bufferMeters, AlertStatus.ACTIVE,
                now, null, now, now, 0L);
    }
}
