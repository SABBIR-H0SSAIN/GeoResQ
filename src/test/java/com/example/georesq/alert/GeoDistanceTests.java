package com.example.georesq.alert;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GeoDistanceTests {
    @Test
    void haversineComputesZeroAndKnownCityDistance() {
        assertThat(GeoDistance.haversineMeters(23.8103, 90.4125, 23.8103, 90.4125)).isZero();

        // Dhaka (23.8103, 90.4125) to Chattogram (22.3569, 91.7832) is ~214.2 km
        double dhakaToChattogram = GeoDistance.haversineMeters(23.8103, 90.4125, 22.3569, 91.7832);
        assertThat(dhakaToChattogram).isBetween(213_000.0, 216_000.0);
    }

    @Test
    void classifyRespectsExactInsideNearbyAndOutsideBoundaries() {
        double radius = 1000.0;
        double buffer = 500.0;

        assertThat(GeoDistance.classify(0.0, radius, buffer)).isEqualTo(ProximityBand.INSIDE);
        assertThat(GeoDistance.classify(1000.0, radius, buffer)).isEqualTo(ProximityBand.INSIDE);
        assertThat(GeoDistance.classify(1000.1, radius, buffer)).isEqualTo(ProximityBand.NEARBY);
        assertThat(GeoDistance.classify(1500.0, radius, buffer)).isEqualTo(ProximityBand.NEARBY);
        assertThat(GeoDistance.classify(1500.1, radius, buffer)).isEqualTo(ProximityBand.OUTSIDE);
    }

    @Test
    void classifyHandlesZeroWarningBuffer() {
        assertThat(GeoDistance.classify(500.0, 500.0, 0.0)).isEqualTo(ProximityBand.INSIDE);
        assertThat(GeoDistance.classify(500.1, 500.0, 0.0)).isEqualTo(ProximityBand.OUTSIDE);
    }
}
