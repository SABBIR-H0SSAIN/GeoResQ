package com.example.georesq.alert;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NearbyAlertService {
    private final CachingAlertQueryProxy activeAlertProxy;
    private final Map<ZoneType, ProximityStrategy> strategies;

    public NearbyAlertService(CachingAlertQueryProxy activeAlertProxy, List<ProximityStrategy> strategyList) {
        this.activeAlertProxy = activeAlertProxy;
        Map<ZoneType, ProximityStrategy> map = new EnumMap<>(ZoneType.class);
        for (ProximityStrategy strategy : strategyList) {
            map.put(strategy.supports(), strategy);
        }
        this.strategies = Map.copyOf(map);
    }

    public List<NearbyAlertResponse> findNearby(double latitude, double longitude) {
        validateCoordinates(latitude, longitude);
        return activeAlertProxy.findActiveAlerts().stream()
                .map(alert -> evaluate(alert, latitude, longitude))
                .filter(item -> item.proximityBand() != ProximityBand.OUTSIDE)
                .sorted(Comparator
                        .comparing((NearbyAlertResponse item) -> item.proximityBand() == ProximityBand.INSIDE ? 0 : 1)
                        .thenComparingDouble(NearbyAlertResponse::distanceMeters))
                .toList();
    }

    ProximityStrategy strategyFor(ZoneType zoneType) {
        ProximityStrategy strategy = strategies.get(zoneType);
        if (strategy == null) {
            throw new IllegalStateException("No proximity strategy registered for zone type: " + zoneType);
        }
        return strategy;
    }

    private NearbyAlertResponse evaluate(AlertResponse alert, double latitude, double longitude) {
        ProximityResult result = strategyFor(alert.zoneType()).evaluate(alert, latitude, longitude);
        return new NearbyAlertResponse(alert, result.band(), result.distanceMeters());
    }

    private static void validateCoordinates(double latitude, double longitude) {
        if (Double.isNaN(latitude) || latitude < -90.0 || latitude > 90.0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Latitude must be between -90 and 90.");
        }
        if (Double.isNaN(longitude) || longitude < -180.0 || longitude > 180.0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Longitude must be between -180 and 180.");
        }
    }
}
