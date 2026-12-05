package com.example.georesq.mission.dto;

import java.math.BigDecimal;

import com.example.georesq.team.TeamAvailability;
import com.example.georesq.team.TeamVerification;

public record EligibleTeamCandidateDto(
		Long teamId,
		String teamName,
		String contact,
		BigDecimal baseLatitude,
		BigDecimal baseLongitude,
		double distanceKm,
		TeamVerification verification,
		TeamAvailability availability
) {
}
