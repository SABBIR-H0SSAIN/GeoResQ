package com.example.georesq.mission.dto;

import com.example.georesq.mission.MissionStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateMissionStatusDto(
		@NotNull(message = "Target status is required")
		MissionStatus status,
		@Size(max = 500, message = "Notes cannot exceed 500 characters")
		String notes
) {
}
