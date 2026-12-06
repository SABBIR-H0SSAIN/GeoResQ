package com.example.georesq.alert;

/**
 * Strategy for evaluating whether a coordinate falls inside, nearby, or outside an alert zone.
 */
public interface ProximityStrategy {
    ZoneType supports();

    ProximityResult evaluate(AlertResponse alert, double userLatitude, double userLongitude);
}
