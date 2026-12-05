package com.example.georesq.alert;

public record NearbyAlertResponse(
        AlertResponse alert,
        ProximityBand proximityBand,
        double distanceMeters) {
}
