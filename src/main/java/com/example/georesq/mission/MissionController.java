package com.example.georesq.mission;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.mission.dto.AssignMissionDto;
import com.example.georesq.mission.dto.EligibleTeamCandidateDto;
import com.example.georesq.mission.dto.MissionResponse;
import com.example.georesq.mission.dto.UpdateMissionStatusDto;
import com.example.georesq.request.dto.EmergencyMapMarkerResponse;

import jakarta.validation.Valid;

@RestController
public class MissionController {

	private final MissionService missionService;

	public MissionController(MissionService missionService) {
		this.missionService = missionService;
	}

	@GetMapping("/api/v1/missions/eligible-teams")
	public List<EligibleTeamCandidateDto> eligibleTeams(
			@RequestParam Long requestId,
			@AuthenticationPrincipal UserPrincipal actor
	) {
		return missionService.rankEligibleTeamsForRequest(requestId, actor);
	}

	@PostMapping("/api/v1/missions")
	public ResponseEntity<MissionResponse> assign(
			@Valid @RequestBody AssignMissionDto dto,
			@AuthenticationPrincipal UserPrincipal actor
	) {
		MissionResponse created = missionService.assignMission(dto, actor);
		return ResponseEntity.created(URI.create("/api/v1/missions/" + created.id())).body(created);
	}

	@GetMapping("/api/v1/missions")
	public List<MissionResponse> list(@AuthenticationPrincipal UserPrincipal actor) {
		return missionService.listMissionsForActor(actor);
	}

	@GetMapping("/api/v1/missions/{id}")
	public MissionResponse getOne(
			@PathVariable Long id,
			@AuthenticationPrincipal UserPrincipal actor
	) {
		return missionService.getMission(id, actor);
	}

	@PatchMapping("/api/v1/missions/{id}/status")
	public MissionResponse updateStatus(
			@PathVariable Long id,
			@Valid @RequestBody UpdateMissionStatusDto dto,
			@AuthenticationPrincipal UserPrincipal actor
	) {
		return missionService.updateStatus(id, dto, actor);
	}

	@GetMapping("/api/v1/missions/mine/map")
	public List<EmergencyMapMarkerResponse> assignedMapMarkers(@AuthenticationPrincipal UserPrincipal actor) {
		return missionService.listAssignedTeamMapMarkers(actor);
	}
}
