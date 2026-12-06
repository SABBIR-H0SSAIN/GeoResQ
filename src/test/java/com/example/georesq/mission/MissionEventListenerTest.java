package com.example.georesq.mission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.example.georesq.request.EmergencyCategory;
import com.example.georesq.request.EmergencyRequest;
import com.example.georesq.request.EmergencyRequestRepository;
import com.example.georesq.request.EmergencyRequestStatus;
import com.example.georesq.team.RescueTeam;
import com.example.georesq.team.RescueTeamRepository;
import com.example.georesq.team.TeamAvailability;
import com.example.georesq.team.TeamVerification;
import com.example.georesq.user.UserAccount;

@ExtendWith(MockitoExtension.class)
class MissionEventListenerTest {

	@Mock
	private EmergencyRequestRepository requestRepository;
	@Mock
	private RescueTeamRepository teamRepository;
	@Mock
	private SimpMessagingTemplate messagingTemplate;

	@Test
	void completionRestoresPreviouslyAvailableVerifiedTeam() {
		MissionEventListener listener = new MissionEventListener(requestRepository, teamRepository, messagingTemplate);
		EmergencyRequest request = requestInStatus(10L, EmergencyRequestStatus.IN_PROGRESS);
		RescueTeam team = mock(RescueTeam.class);
		when(team.getVerification()).thenReturn(TeamVerification.VERIFIED);

		when(requestRepository.findById(10L)).thenReturn(Optional.of(request));
		when(teamRepository.findById(20L)).thenReturn(Optional.of(team));

		listener.synchronizeRequestAndTeam(new MissionStatusChangedEvent(
				5L, 10L, 20L, MissionStatus.ARRIVED, MissionStatus.COMPLETED,
				TeamAvailability.AVAILABLE, "leader@example.com", Instant.now()));

		assertThat(request.getStatus()).isEqualTo(EmergencyRequestStatus.RESOLVED);
		verify(team).updateAvailability(TeamAvailability.AVAILABLE);
		verify(requestRepository).save(request);
		verify(teamRepository).save(team);
	}

	@Test
	void completionPreservesPreviouslyUnavailableTeam() {
		MissionEventListener listener = new MissionEventListener(requestRepository, teamRepository, messagingTemplate);
		EmergencyRequest request = requestInStatus(12L, EmergencyRequestStatus.IN_PROGRESS);
		RescueTeam team = mock(RescueTeam.class);

		when(requestRepository.findById(12L)).thenReturn(Optional.of(request));
		when(teamRepository.findById(22L)).thenReturn(Optional.of(team));

		listener.synchronizeRequestAndTeam(new MissionStatusChangedEvent(
				7L, 12L, 22L, MissionStatus.ARRIVED, MissionStatus.COMPLETED,
				TeamAvailability.UNAVAILABLE, "leader@example.com", Instant.now()));

		assertThat(request.getStatus()).isEqualTo(EmergencyRequestStatus.RESOLVED);
		verify(team).updateAvailability(TeamAvailability.UNAVAILABLE);
		verify(team, never()).updateAvailability(TeamAvailability.AVAILABLE);
		verify(requestRepository).save(request);
		verify(teamRepository).save(team);
	}

	@Test
	void declineRestoresRequestToPendingAndRestoresPreviouslyAvailableTeam() {
		MissionEventListener listener = new MissionEventListener(requestRepository, teamRepository, messagingTemplate);
		EmergencyRequest request = requestInStatus(11L, EmergencyRequestStatus.ASSIGNED);
		RescueTeam team = mock(RescueTeam.class);
		when(team.getVerification()).thenReturn(TeamVerification.VERIFIED);

		when(requestRepository.findById(11L)).thenReturn(Optional.of(request));
		when(teamRepository.findById(21L)).thenReturn(Optional.of(team));

		listener.synchronizeRequestAndTeam(new MissionStatusChangedEvent(
				6L, 11L, 21L, MissionStatus.ASSIGNED, MissionStatus.DECLINED,
				TeamAvailability.AVAILABLE, "leader@example.com", Instant.now()));

		assertThat(request.getStatus()).isEqualTo(EmergencyRequestStatus.PENDING);
		verify(team).updateAvailability(TeamAvailability.AVAILABLE);
		verify(requestRepository).save(request);
		verify(teamRepository).save(team);
	}

	@Test
	void cancellationRestoresRequestToPendingAndPreservesPreviouslyUnavailableTeam() {
		MissionEventListener listener = new MissionEventListener(requestRepository, teamRepository, messagingTemplate);
		EmergencyRequest request = requestInStatus(13L, EmergencyRequestStatus.IN_PROGRESS);
		RescueTeam team = mock(RescueTeam.class);

		when(requestRepository.findById(13L)).thenReturn(Optional.of(request));
		when(teamRepository.findById(23L)).thenReturn(Optional.of(team));

		listener.synchronizeRequestAndTeam(new MissionStatusChangedEvent(
				8L, 13L, 23L, MissionStatus.ON_THE_WAY, MissionStatus.CANCELLED,
				TeamAvailability.UNAVAILABLE, "admin@example.com", Instant.now()));

		assertThat(request.getStatus()).isEqualTo(EmergencyRequestStatus.PENDING);
		verify(team).updateAvailability(TeamAvailability.UNAVAILABLE);
		verify(team, never()).updateAvailability(TeamAvailability.AVAILABLE);
		verify(requestRepository).save(request);
		verify(teamRepository).save(team);
	}

	private EmergencyRequest requestInStatus(long id, EmergencyRequestStatus status) {
		UserAccount citizen = mock(UserAccount.class);
		EmergencyRequest request = new EmergencyRequest(
				citizen, null, EmergencyCategory.FLOOD_RESCUE, "Flood incident", 3, 22.8, 89.5);
		request.setId(id);
		request.setStatus(status);
		return request;
	}
}
