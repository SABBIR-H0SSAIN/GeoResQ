package com.example.georesq.alert;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record AlertRequest(
        @NotBlank(message = "Enter an alert title.")
        @Size(max = 160, message = "Title must be at most 160 characters.")
        String title,
        @NotNull(message = "Select a disaster type.")
        DisasterType disasterType,
        @NotNull(message = "Select a severity level.")
        AlertSeverity severity,
        @NotBlank(message = "Enter a description and safety guidance.")
        @Size(max = 2000, message = "Description must be at most 2000 characters.")
        String description,
        @NotNull(message = "Select a zone type.")
        ZoneType zoneType,
        @NotNull(message = "Enter the zone center latitude.")
        @DecimalMin(value = "-90", message = "Latitude must be at least -90.")
        @DecimalMax(value = "90", message = "Latitude must be at most 90.")
        @Digits(integer = 3, fraction = 6, message = "Use up to six decimal places.")
        BigDecimal centerLatitude,
        @NotNull(message = "Enter the zone center longitude.")
        @DecimalMin(value = "-180", message = "Longitude must be at least -180.")
        @DecimalMax(value = "180", message = "Longitude must be at most 180.")
        @Digits(integer = 3, fraction = 6, message = "Use up to six decimal places.")
        BigDecimal centerLongitude,
        @NotNull(message = "Enter the warning radius in meters.")
        @Positive(message = "Radius must be greater than zero.")
        Double radiusMeters,
        @NotNull(message = "Enter the warning buffer in meters.")
        @PositiveOrZero(message = "Warning buffer cannot be negative.")
        Double warningBufferMeters) {
}
