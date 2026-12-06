package com.example.georesq.alert;

import org.springframework.stereotype.Component;

@Component
public class SquareProximityStrategy implements ProximityStrategy {
    @Override
    public ZoneType supports() {
        return ZoneType.SQUARE;
    }

    @Override
    public ProximityResult evaluate(AlertResponse alert, double userLatitude, double userLongitude) {
        double centerLat = alert.centerLatitude().doubleValue();
        double centerLng = alert.centerLongitude().doubleValue();
        double northSouth = GeoDistance.northSouthMeters(centerLat, userLatitude);
        double eastWest = GeoDistance.eastWestMeters(centerLat, centerLng, userLatitude, userLongitude);
        double chebyshevDistance = Math.max(northSouth, eastWest);
        ProximityBand band = GeoDistance.classify(
                chebyshevDistance, alert.radiusMeters(), alert.warningBufferMeters());
        return new ProximityResult(band, Math.round(chebyshevDistance * 10.0) / 10.0);
    }
}
