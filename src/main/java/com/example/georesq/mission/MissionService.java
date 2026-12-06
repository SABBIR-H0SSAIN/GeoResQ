package com.example.georesq.mission;

import java.time.Instant;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.georesq.common.exception.ConflictException;
import com.example.georesq.common.exception.ForbiddenActionException;
import com.example.georesq.common.exception.ResourceNotFoundException;
import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.mission.dto.AssignMissionDto;
import com.example.georesq.mission.dto.EligibleTeamCandidateDto;
import com.example.georesq.mission.dto.MissionResponse;
import com.example.georesq.mission.dto.UpdateMissionStatusDto;
import com.example.georesq.request.EmergencyRequest;
import com.example.georesq.request.EmergencyRequestRepository;
import com.example.georesq.request.EmergencyRequestStatus;
import com.example.georesq.request.dto.EmergencyMapMarkerResponse;
import com.example.georesq.team.RescueTeam;
import com.example.georesq.team.RescueTeamRepository;
import com.example.georesq.team.TeamAvailability;
import com.example.georesq.team.TeamVerification;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

@Service
public class MissionService {

	public static final EnumSet<MissionStatus> ACTIVE_STATUSES = EnumSet.of(
			MissionStatus.ASSIGNED,
			MissionStatus.ACCEPTED,
			MissionStatus.ON_THE_WAY,
			MissionStatus.ARRIVED
	);

	private static final double EARTH_RADIUS_KM = 6371.0;

	private final MissionRepository missionRepository;
	private final EmergencyRequestRepository requestRepository;
	private final RescueTeamRepository teamRepository;
	private final UserAccountRepository accountRepository;
	private final ApplicationEventPublisher eventPublisher;

	public MissionService(
			MissionRepository missionRepository,
			EmergencyRequestRepository requestRepository,
			RescueTeamRepository teamRepository,
			UserAccountRepository accountRepository,
			ApplicationEventPublisher eventPublisher
	) {
		this.missionRepository = missionRepository;
		this.requestRepository = requestRepository;
		this.teamRepository = teamRepository;
		this.accountRepository = accountRepository;
		this.eventPublisher = eventPublisher;
	}

	@Transactional(readOnly = true)
	public List<EligibleTeamCandidateDto> rankEligibleTeamsForRequest(Long requestId, UserPrincipal actor) {
		assertAdmin(actor);
		EmergencyRequest request = requestRepository.findById(requestId)
				.orElseThrow(() -> new ResourceNotFoundException("Emergency request not found: " + requestId));
		return teamRepository.findByVerificationAndAvailability(
						TeamVerification.VERIFIED,
						TeamAvailability.AVAILABLE
				).stream()
				.filter(team -> !missionRepository.existsByTeamIdAndStatusIn(team.getId(), ACTIVE_STATUSES))
				.map(team -> new EligibleTeamCandidateDto(
						team.getId(),
						team.getName(),
						team.getContact(),
						team.getBaseLatitude(),
						team.getBaseLongitude(),
						haversineKm(
								team.getBaseLatitude().doubleValue(),
								team.getBaseLongitude().doubleValue(),
								request.getLatitude(),
								request.getLongitude()
						),
						team.getVerification(),
						team.getAvailability()
				))
				.sorted(Comparator.comparingDouble(EligibleTeamCandidateDto::distanceKm))
				.toList();
	}

	@Transactional
	public MissionResponse assignMission(AssignMissionDto dto, UserPrincipal actor) {
		assertAdmin(actor);
		EmergencyRequest request = requestRepository.findById(dto.requestId())
				.orElseThrow(() -> new ResourceNotFoundException("Emergency request not found: " + dto.requestId()));
		if (request.getStatus() != EmergencyRequestStatus.PENDING) {
			throw new ConflictException("Only pending emergency requests can be assigned a mission.");
		}
		if (missionRepository.existsByRequestIdAndStatusIn(request.getId(), ACTIVE_STATUSES)) {
			throw new ConflictException("Emergency request already has an active mission.");
		}

		RescueTeam team = teamRepository.findById(dto.teamId())
				.orElseThrow(() -> new ResourceNotFoundException("Rescue team not found: " + dto.teamId()));
		if (team.getVerification() != TeamVerification.VERIFIED
				|| team.getAvailability() != TeamAvailability.AVAILABLE) {
			throw new ConflictException("Rescue team must be VERIFIED and AVAILABLE for mission assignment.");
		}
		if (missionRepository.existsByTeamIdAndStatusIn(team.getId(), ACTIVE_STATUSES)) {
			throw new ConflictException("Rescue team already has an active mission.");
		}

		UserAccount admin = accountRepository.findById(actor.accountId())
				.orElseThrow(() -> new ResourceNotFoundException("Admin account not found."));
		String cleanNotes = dto.notes() != null ? dto.notes().trim() : null;
		Mission mission = missionRepository.save(new Mission(request, team, admin, cleanNotes));

		eventPublisher.publishEvent(new MissionStatusChangedEvent(
				mission.getId(),
				request.getId(),
				team.getId(),
				null,
				MissionStatus.ASSIGNED,
				mission.getPreviousTeamAvailability(),
				actor.getUsername(),
				Instant.now()
		));
		return MissionResponse.from(mission);
	}

	@Transactional
	public MissionResponse updateStatus(Long missionId, UpdateMissionStatusDto dto, UserPrincipal actor) {
		Mission mission = findMissionOrThrow(missionId);
		assertCanUpdateMissionStatus(mission, actor);
		MissionStatus previousStatus = mission.getStatus();
		mission.transitionTo(dto.status(), dto.notes());
		Mission saved = missionRepository.save(mission);

		eventPublisher.publishEvent(new MissionStatusChangedEvent(
				saved.getId(),
				saved.getRequest().getId(),
				saved.getTeam().getId(),
				previousStatus,
				saved.getStatus(),
				saved.getPreviousTeamAvailability(),
				actor.getUsername(),
				Instant.now()
		));
		return MissionResponse.from(saved);
	}

	@Transactional(readOnly = true)
	public List<MissionResponse> listMissionsForActor(UserPrincipal actor) {
		List<Mission> missions;
		if (actor.hasRole(RoleName.ADMIN)) {
			missions = missionRepository.findAllByOrderByAssignedAtDesc();
		} else if (actor.hasRole(RoleName.RESCUE_TEAM)) {
			missions = missionRepository.findByTeamLeaderIdOrderByAssignedAtDesc(actor.accountId());
		} else {
			missions = missionRepository.findByRequestCitizenIdOrderByAssignedAtDesc(actor.accountId());
		}
		return missions.stream().map(MissionResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public MissionResponse getMission(Long missionId, UserPrincipal actor) {
		Mission mission = findMissionOrThrow(missionId);
		assertCanViewMission(mission, actor);
		return MissionResponse.from(mission);
	}

	@Transactional(readOnly = true)
	public Optional<Long> latestMissionIdForRequest(Long requestId, UserPrincipal actor) {
		return missionRepository.findFirstByRequestIdOrderByAssignedAtDescIdDesc(requestId).map(mission -> {
			assertCanViewMission(mission, actor);
			return mission.getId();
		});
	}

	@Transactional(readOnly = true)
	public List<EmergencyMapMarkerResponse> listAssignedTeamMapMarkers(UserPrincipal actor) {
		if (!actor.hasRole(RoleName.RESCUE_TEAM)) {
			throw new ForbiddenActionException("Rescue team role is required.");
		}
		return missionRepository.findByTeamLeaderIdAndStatusInOrderByAssignedAtDesc(actor.accountId(), ACTIVE_STATUSES)
				.stream()
				.map(m -> EmergencyMapMarkerResponse.fromRequest(m.getRequest(), m.getId()))
				.toList();
	}

	@Transactional(readOnly = true)
	public Mission findMissionOrThrow(Long missionId) {
		return missionRepository.findById(missionId)
				.orElseThrow(() -> new ResourceNotFoundException("Mission not found: " + missionId));
	}

	public void assertCanViewMission(Mission mission, UserPrincipal actor) {
		if (actor.hasRole(RoleName.ADMIN) || mission.isParticipant(actor.accountId())) {
			return;
		}
		throw new ForbiddenActionException("You are not authorized to access this mission.");
	}

	private void assertCanUpdateMissionStatus(Mission mission, UserPrincipal actor) {
		if (actor.hasRole(RoleName.ADMIN)) {
			return;
		}
		boolean isAssignedLeader = actor.hasRole(RoleName.RESCUE_TEAM)
				&& mission.getTeam().getLeader() != null
				&& mission.getTeam().getLeader().getId() != null
				&& mission.getTeam().getLeader().getId().equals(actor.accountId());
		if (!isAssignedLeader) {
			throw new ForbiddenActionException("Only the assigned rescue team or an admin can update mission status.");
		}
	}

	private void assertAdmin(UserPrincipal actor) {
		if (!actor.hasRole(RoleName.ADMIN)) {
			throw new ForbiddenActionException("Admin role is required.");
		}
	}

	static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
		double dLat = Math.toRadians(lat2 - lat1);
		double dLon = Math.toRadians(lon2 - lon1);
		double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
				+ Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
				* Math.sin(dLon / 2) * Math.sin(dLon / 2);
		double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
		return Math.round(EARTH_RADIUS_KM * c * 100.0) / 100.0;
	}
}
