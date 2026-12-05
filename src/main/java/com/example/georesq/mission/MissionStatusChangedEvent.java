package com.example.georesq.mission;

import java.time.Instant;

import com.example.georesq.team.TeamAvailability;

public record MissionStatusChangedEvent(
		Long missionId,
		Long requestId,
		Long teamId,
		MissionStatus previousStatus,
		MissionStatus newStatus,
		TeamAvailability previousTeamAvailability,
		String actorEmail,
		Instant occurredAt
) {
}
