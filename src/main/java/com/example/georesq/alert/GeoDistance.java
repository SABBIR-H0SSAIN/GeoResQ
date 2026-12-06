package com.example.georesq.alert;

final class GeoDistance {
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;

    private GeoDistance() {
    }

    static double haversineMeters(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_METERS * c;
    }

    static double northSouthMeters(double lat1, double lat2) {
        return haversineMeters(lat1, 0.0, lat2, 0.0);
    }

    static double eastWestMeters(double lat1, double lng1, double lat2, double lng2) {
        double meanLatRad = Math.toRadians((lat1 + lat2) / 2.0);
        double dLngRad = Math.toRadians(Math.abs(lng2 - lng1));
        return EARTH_RADIUS_METERS * dLngRad * Math.cos(meanLatRad);
    }

    static ProximityBand classify(double distanceMeters, double radiusMeters, double warningBufferMeters) {
        if (distanceMeters <= radiusMeters) {
            return ProximityBand.INSIDE;
        }
        if (distanceMeters <= radiusMeters + warningBufferMeters) {
            return ProximityBand.NEARBY;
        }
        return ProximityBand.OUTSIDE;
    }
}
