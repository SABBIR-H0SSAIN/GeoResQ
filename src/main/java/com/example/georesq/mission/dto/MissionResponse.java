package com.example.georesq.mission.dto;

import java.time.Instant;
import java.util.Set;

import com.example.georesq.mission.Mission;
import com.example.georesq.mission.MissionState;
import com.example.georesq.mission.MissionStatus;
import com.example.georesq.request.EmergencyCategory;

public record MissionResponse(
		Long id,
		Long requestId,
		EmergencyCategory category,
		String requestDescription,
		int peopleCount,
		double latitude,
		double longitude,
		Long citizenId,
		String citizenName,
		Long teamId,
		String teamName,
		String teamContact,
		MissionStatus status,
		Set<MissionStatus> allowedNextStatuses,
		String notes,
		Instant assignedAt,
		Instant updatedAt,
		Instant completedAt
) {

	public static MissionResponse from(Mission mission) {
		return new MissionResponse(
				mission.getId(),
				mission.getRequest().getId(),
				mission.getRequest().getCategory(),
				mission.getRequest().getDescription(),
				mission.getRequest().getPeopleCount(),
				mission.getRequest().getLatitude(),
				mission.getRequest().getLongitude(),
				mission.getRequest().getCitizen().getId(),
				mission.getRequest().getCitizen().getFullName(),
				mission.getTeam().getId(),
				mission.getTeam().getName(),
				mission.getTeam().getContact(),
				mission.getStatus(),
				MissionState.fromStatus(mission.getStatus()).getAllowedNextStatuses(),
				mission.getNotes(),
				mission.getAssignedAt(),
				mission.getUpdatedAt(),
				mission.getCompletedAt()
		);
	}
}
