package com.example.georesq.request.dto;

import java.time.Instant;

import com.example.georesq.request.EmergencyCategory;
import com.example.georesq.request.EmergencyRequest;
import com.example.georesq.request.EmergencyRequestStatus;

public record EmergencyRequestResponse(
		Long id,
		Long citizenId,
		String citizenName,
		Long alertId,
		EmergencyCategory category,
		String description,
		int peopleCount,
		double latitude,
		double longitude,
		EmergencyRequestStatus status,
		Instant createdAt,
		Instant updatedAt
) {

	public static EmergencyRequestResponse from(EmergencyRequest request) {
		return new EmergencyRequestResponse(
				request.getId(),
				request.getCitizen().getId(),
				request.getCitizen().getFullName(),
				request.getAlertId(),
				request.getCategory(),
				request.getDescription(),
				request.getPeopleCount(),
				request.getLatitude(),
				request.getLongitude(),
				request.getStatus(),
				request.getCreatedAt(),
				request.getUpdatedAt()
		);
	}
}
