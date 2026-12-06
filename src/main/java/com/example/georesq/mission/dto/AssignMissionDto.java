package com.example.georesq.mission.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AssignMissionDto(
		@NotNull(message = "Request ID is required")
		Long requestId,
		@NotNull(message = "Team ID is required")
		Long teamId,
		@Size(max = 500, message = "Notes cannot exceed 500 characters")
		String notes
) {
}
