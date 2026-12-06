package com.example.georesq.alert;

import java.math.BigDecimal;
import java.time.Instant;

public record AlertResponse(
        long id,
        long creatorId,
        String title,
        DisasterType disasterType,
        AlertSeverity severity,
        String description,
        ZoneType zoneType,
        BigDecimal centerLatitude,
        BigDecimal centerLongitude,
        double radiusMeters,
        double warningBufferMeters,
        AlertStatus status,
        Instant publishedAt,
        Instant resolvedAt,
        Instant createdAt,
        Instant updatedAt,
        long version) {
    public static AlertResponse from(DisasterAlert alert) {
        return new AlertResponse(
                alert.getId(),
                alert.getCreator().getId(),
                alert.getTitle(),
                alert.getDisasterType(),
                alert.getSeverity(),
                alert.getDescription(),
                alert.getZoneType(),
                alert.getCenterLatitude(),
                alert.getCenterLongitude(),
                alert.getRadiusMeters(),
                alert.getWarningBufferMeters(),
                alert.getStatus(),
                alert.getPublishedAt(),
                alert.getResolvedAt(),
                alert.getCreatedAt(),
                alert.getUpdatedAt(),
                alert.getVersion() == null ? 0L : alert.getVersion());
    }
}
