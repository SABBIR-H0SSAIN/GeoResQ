package com.example.georesq.alert;

import java.util.List;

public record NearbyCheckResponse(
        String locationSource,
        Double latitude,
        Double longitude,
        List<NearbyAlertResponse> alerts) {
}
