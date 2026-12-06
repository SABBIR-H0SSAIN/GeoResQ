package com.example.georesq.mission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.example.georesq.common.exception.ConflictException;
import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.mission.dto.AssignMissionDto;
import com.example.georesq.mission.dto.EligibleTeamCandidateDto;
import com.example.georesq.mission.dto.MissionResponse;
import com.example.georesq.request.EmergencyCategory;
import com.example.georesq.request.EmergencyRequest;
import com.example.georesq.request.EmergencyRequestRepository;
import com.example.georesq.team.RescueTeam;
import com.example.georesq.team.RescueTeamRepository;
import com.example.georesq.team.TeamAvailability;
import com.example.georesq.team.TeamVerification;
import com.example.georesq.user.Role;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class MissionServiceTest {

	@Mock
	private MissionRepository missionRepository;
	@Mock
	private EmergencyRequestRepository requestRepository;
	@Mock
	private RescueTeamRepository teamRepository;
	@Mock
	private UserAccountRepository accountRepository;
	@Mock
	private ApplicationEventPublisher eventPublisher;

	private MissionService missionService;
	private UserAccount admin;
	private UserPrincipal adminPrincipal;
	private UserAccount citizen;
	private EmergencyRequest pendingRequest;

	@BeforeEach
	void setUp() {
		missionService = new MissionService(
				missionRepository, requestRepository, teamRepository, accountRepository, eventPublisher);

		Role adminRole = mock(Role.class);
		when(adminRole.getName()).thenReturn(RoleName.ADMIN);
		admin = mock(UserAccount.class);
		when(admin.getId()).thenReturn(1L);
		when(admin.getEmail()).thenReturn("admin@example.com");
		when(admin.isEnabled()).thenReturn(true);
		when(admin.getRoles()).thenReturn(Set.of(adminRole));
		adminPrincipal = new UserPrincipal(admin);

		citizen = mock(UserAccount.class);
		pendingRequest = new EmergencyRequest(
				citizen, null, EmergencyCategory.FLOOD_RESCUE, "Flooded road", 3, 22.8456, 89.5403);
		pendingRequest.setId(100L);
	}

	@Test
	void assignMissionRejectsUnverifiedTeam() {
		RescueTeam pendingTeam = mock(RescueTeam.class);
		when(pendingTeam.getVerification()).thenReturn(TeamVerification.PENDING);

		when(requestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
		when(missionRepository.existsByRequestIdAndStatusIn(100L, MissionService.ACTIVE_STATUSES)).thenReturn(false);
		when(teamRepository.findById(200L)).thenReturn(Optional.of(pendingTeam));

		assertThatThrownBy(() -> missionService.assignMission(
				new AssignMissionDto(100L, 200L, "Dispatch"), adminPrincipal))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void assignMissionSucceedsAndPublishesEventForVerifiedAvailableTeam() {
		when(citizen.getId()).thenReturn(2L);
		when(citizen.getFullName()).thenReturn("Citizen");

		RescueTeam verifiedTeam = mock(RescueTeam.class);
		when(verifiedTeam.getId()).thenReturn(201L);
		when(verifiedTeam.getName()).thenReturn("Alpha Team");
		when(verifiedTeam.getContact()).thenReturn("01733333333");
		when(verifiedTeam.getVerification()).thenReturn(TeamVerification.VERIFIED);
		when(verifiedTeam.getAvailability()).thenReturn(TeamAvailability.AVAILABLE);

		when(requestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
		when(missionRepository.existsByRequestIdAndStatusIn(100L, MissionService.ACTIVE_STATUSES)).thenReturn(false);
		when(teamRepository.findById(201L)).thenReturn(Optional.of(verifiedTeam));
		when(missionRepository.existsByTeamIdAndStatusIn(201L, MissionService.ACTIVE_STATUSES)).thenReturn(false);
		when(accountRepository.findById(1L)).thenReturn(Optional.of(admin));
		when(missionRepository.save(any(Mission.class))).thenAnswer(inv -> {
			Mission m = inv.getArgument(0);
			m.setId(300L);
			return m;
		});

		MissionResponse response = missionService.assignMission(
				new AssignMissionDto(100L, 201L, "Proceed immediately"), adminPrincipal);

		assertThat(response.id()).isEqualTo(300L);
		assertThat(response.status()).isEqualTo(MissionStatus.ASSIGNED);
		verify(eventPublisher).publishEvent(any(MissionStatusChangedEvent.class));
	}

	@Test
	void rankEligibleTeamsOrdersByClosestDistance() {
		RescueTeam farTeam = mock(RescueTeam.class);
		when(farTeam.getId()).thenReturn(1L);
		when(farTeam.getName()).thenReturn("Far Team");
		when(farTeam.getContact()).thenReturn("01700000001");
		when(farTeam.getBaseLatitude()).thenReturn(new BigDecimal("23.810300"));
		when(farTeam.getBaseLongitude()).thenReturn(new BigDecimal("90.412500"));
		when(farTeam.getVerification()).thenReturn(TeamVerification.VERIFIED);
		when(farTeam.getAvailability()).thenReturn(TeamAvailability.AVAILABLE);

		RescueTeam nearTeam = mock(RescueTeam.class);
		when(nearTeam.getId()).thenReturn(2L);
		when(nearTeam.getName()).thenReturn("Near Team");
		when(nearTeam.getContact()).thenReturn("01700000002");
		when(nearTeam.getBaseLatitude()).thenReturn(new BigDecimal("22.850000"));
		when(nearTeam.getBaseLongitude()).thenReturn(new BigDecimal("89.545000"));
		when(nearTeam.getVerification()).thenReturn(TeamVerification.VERIFIED);
		when(nearTeam.getAvailability()).thenReturn(TeamAvailability.AVAILABLE);

		when(requestRepository.findById(100L)).thenReturn(Optional.of(pendingRequest));
		when(teamRepository.findByVerificationAndAvailability(
				TeamVerification.VERIFIED, TeamAvailability.AVAILABLE))
				.thenReturn(List.of(farTeam, nearTeam));

		List<EligibleTeamCandidateDto> ranked = missionService.rankEligibleTeamsForRequest(100L, adminPrincipal);
		assertThat(ranked).extracting(EligibleTeamCandidateDto::teamName)
				.containsExactly("Near Team", "Far Team");
	}
}
