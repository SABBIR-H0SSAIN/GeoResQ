package com.example.georesq.mission;

import java.time.Instant;

public record MissionStatusChangedEvent(
		Long missionId,
		Long requestId,
		Long teamId,
		MissionStatus previousStatus,
		MissionStatus newStatus,
		String actorEmail,
		Instant occurredAt
) {
}
