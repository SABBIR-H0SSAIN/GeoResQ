package com.example.georesq.alert;

import org.springframework.stereotype.Component;

@Component
public class CircleProximityStrategy implements ProximityStrategy {
    @Override
    public ZoneType supports() {
        return ZoneType.CIRCLE;
    }

    @Override
    public ProximityResult evaluate(AlertResponse alert, double userLatitude, double userLongitude) {
        double distance = GeoDistance.haversineMeters(
                alert.centerLatitude().doubleValue(),
                alert.centerLongitude().doubleValue(),
                userLatitude,
                userLongitude);
        ProximityBand band = GeoDistance.classify(distance, alert.radiusMeters(), alert.warningBufferMeters());
        return new ProximityResult(band, Math.round(distance * 10.0) / 10.0);
    }
}
