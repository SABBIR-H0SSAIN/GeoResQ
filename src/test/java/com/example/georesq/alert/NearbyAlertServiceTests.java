package com.example.georesq.alert;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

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
        assertThat(inside.getFirst().proximityBand()).isEqualTo(ProximityBand.INSIDE);

        // ~1,200 m north (0.0108 deg lat) -> NEARBY
        List<NearbyAlertResponse> nearby = service.findNearby(23.8211, 90.4125);
        assertThat(nearby).hasSize(1);
        assertThat(nearby.getFirst().proximityBand()).isEqualTo(ProximityBand.NEARBY);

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
        assertThat(inside.getFirst().proximityBand()).isEqualTo(ProximityBand.INSIDE);

        // ~1,250 m north -> NEARBY
        List<NearbyAlertResponse> nearby = service.findNearby(23.8215, 90.4125);
        assertThat(nearby).hasSize(1);
        assertThat(nearby.get(0).proximityBand()).isEqualTo(ProximityBand.NEARBY);

        // ~2,500 m north -> OUTSIDE
        assertThat(service.findNearby(23.8328, 90.4125)).isEmpty();
    }

    @Test
    void squareStrategyUsesMaxAxisChebyshevDistance() {
        AlertResponse square = alert(3L, ZoneType.SQUARE, 1000.0, 500.0);
        given(activeAlertProxy.findActiveAlerts()).willReturn(List.of(square));

        // ~400 m north (inside N-S) and ~1,250 m east (0.0123 deg lng -> in E-W buffer) => NEARBY
        List<NearbyAlertResponse> eastBuffer = service.findNearby(23.8139, 90.4248);
        assertThat(eastBuffer).hasSize(1);
        assertThat(eastBuffer.getFirst().proximityBand()).isEqualTo(ProximityBand.NEARBY);

        // ~400 m north and ~2,000 m east (0.0196 deg lng -> outside E-W buffer) => OUTSIDE
        assertThat(service.findNearby(23.8139, 90.4321)).isEmpty();
    }

    @Test
    void strategyResolverSelectsZoneStrategyAndRejectsMissing() {
        assertThat(service.strategyFor(ZoneType.CIRCLE)).isInstanceOf(CircleProximityStrategy.class);
        assertThat(service.strategyFor(ZoneType.SQUARE)).isInstanceOf(SquareProximityStrategy.class);

        NearbyAlertService circleOnly = new NearbyAlertService(
                activeAlertProxy, List.of(new CircleProximityStrategy()));
        assertThatThrownBy(() -> circleOnly.strategyFor(ZoneType.SQUARE))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SQUARE");
    }

    @Test
    void findNearbySortsInsideBeforeNearbyAndByDistance() {
        AlertResponse largeInside = alert(10L, ZoneType.CIRCLE, 2500.0, 500.0);
        AlertResponse smallNearby = alert(11L, ZoneType.CIRCLE, 500.0, 1000.0);
        given(activeAlertProxy.findActiveAlerts()).willReturn(List.of(smallNearby, largeInside));

        // ~1,000 m north: INSIDE largeInside (radius 2500m), NEARBY smallNearby (radius 500m + 1000m)
        List<NearbyAlertResponse> results = service.findNearby(23.8193, 90.4125);
        assertThat(results).extracting(r -> r.alert().id()).containsExactly(10L, 11L);
        assertThat(results).extracting(NearbyAlertResponse::proximityBand)
                .containsExactly(ProximityBand.INSIDE, ProximityBand.NEARBY);
    }

    @Test
    void findNearbyRejectsOutOfRangeCoordinates() {
        assertThatThrownBy(() -> service.findNearby(-90.1, 90.4125))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> service.findNearby(23.8103, 180.1))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> service.findNearby(Double.NaN, 90.4125))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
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
