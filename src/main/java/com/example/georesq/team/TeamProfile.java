package com.example.georesq.team;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record TeamProfile(
        @NotBlank(message = "Enter a team name.") @Size(max = 120) String name,
        @NotBlank(message = "Enter a contact phone number or email address.") @Size(max = 120) String contact,
        @NotNull(message = "Enter the base latitude.")
        @DecimalMin(value = "-90", message = "Latitude must be at least -90.")
        @DecimalMax(value = "90", message = "Latitude must be at most 90.")
        @Digits(integer = 3, fraction = 6, message = "Use up to six decimal places.") BigDecimal baseLatitude,
        @NotNull(message = "Enter the base longitude.")
        @DecimalMin(value = "-180", message = "Longitude must be at least -180.")
        @DecimalMax(value = "180", message = "Longitude must be at most 180.")
        @Digits(integer = 3, fraction = 6, message = "Use up to six decimal places.") BigDecimal baseLongitude) {
    static TeamProfile from(TeamResponse team) {
        return new TeamProfile(team.name(), team.contact(), team.baseLatitude(), team.baseLongitude());
    }
}
