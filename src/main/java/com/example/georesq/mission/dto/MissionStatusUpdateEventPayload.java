package com.example.georesq.mission.dto;

import java.time.Instant;

import com.example.georesq.mission.MissionStatus;

public record MissionStatusUpdateEventPayload(
		Long missionId,
		MissionStatus previousStatus,
		MissionStatus newStatus,
		String updatedBy,
		Instant occurredAt
) {
}
