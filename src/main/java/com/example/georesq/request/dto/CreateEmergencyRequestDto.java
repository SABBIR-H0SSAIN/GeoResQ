package com.example.georesq.request.dto;

import com.example.georesq.request.EmergencyCategory;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateEmergencyRequestDto(
		Long alertId,
		@NotNull(message = "Category is required")
		EmergencyCategory category,
		@NotBlank(message = "Description is required")
		@Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters")
		String description,
		@Min(value = 1, message = "People count must be at least 1")
		@Max(value = 500, message = "People count cannot exceed 500")
		int peopleCount,
		@NotNull(message = "Latitude is required")
		@DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
		@DecimalMax(value = "90.0", message = "Latitude must be <= 90")
		Double latitude,
		@NotNull(message = "Longitude is required")
		@DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
		@DecimalMax(value = "180.0", message = "Longitude must be <= 180")
		Double longitude
) {
}
