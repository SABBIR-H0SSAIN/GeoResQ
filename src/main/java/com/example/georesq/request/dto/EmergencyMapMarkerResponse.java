package com.example.georesq.request.dto;

import com.example.georesq.request.EmergencyCategory;
import com.example.georesq.request.EmergencyRequest;
import com.example.georesq.request.EmergencyRequestStatus;

public record EmergencyMapMarkerResponse(
		Long requestId,
		Long missionId,
		EmergencyCategory category,
		EmergencyRequestStatus status,
		int peopleCount,
		double latitude,
		double longitude,
		String summary
) {

	public static EmergencyMapMarkerResponse fromRequest(EmergencyRequest request, Long missionId) {
		String description = request.getDescription();
		String shortSummary = description.length() > 100
				? description.substring(0, 97) + "..."
				: description;
		return new EmergencyMapMarkerResponse(
				request.getId(),
				missionId,
				request.getCategory(),
				request.getStatus(),
				request.getPeopleCount(),
				request.getLatitude(),
				request.getLongitude(),
				shortSummary
		);
	}
}
