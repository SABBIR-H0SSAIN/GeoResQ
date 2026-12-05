package com.example.georesq.mission;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.example.georesq.mission.dto.MissionStatusUpdateEventPayload;
import com.example.georesq.request.EmergencyRequest;
import com.example.georesq.request.EmergencyRequestRepository;
import com.example.georesq.request.EmergencyRequestStatus;
import com.example.georesq.team.RescueTeam;
import com.example.georesq.team.RescueTeamRepository;
import com.example.georesq.team.TeamAvailability;
import com.example.georesq.team.TeamVerification;

@Component
public class MissionEventListener {

	private final EmergencyRequestRepository requestRepository;
	private final RescueTeamRepository rescueTeamRepository;
	private final SimpMessagingTemplate messagingTemplate;

	public MissionEventListener(
			EmergencyRequestRepository requestRepository,
			RescueTeamRepository rescueTeamRepository,
			SimpMessagingTemplate messagingTemplate
	) {
		this.requestRepository = requestRepository;
		this.rescueTeamRepository = rescueTeamRepository;
		this.messagingTemplate = messagingTemplate;
	}

	@EventListener
	@Transactional
	public void synchronizeRequestAndTeam(MissionStatusChangedEvent event) {
		EmergencyRequest request = requestRepository.findById(event.requestId()).orElse(null);
		RescueTeam team = rescueTeamRepository.findById(event.teamId()).orElse(null);
		if (request == null || team == null) {
			return;
		}

		switch (event.newStatus()) {
			case ASSIGNED -> {
				request.setStatus(EmergencyRequestStatus.ASSIGNED);
				team.updateAvailability(TeamAvailability.UNAVAILABLE);
			}
			case ACCEPTED, ON_THE_WAY, ARRIVED -> {
				request.setStatus(EmergencyRequestStatus.IN_PROGRESS);
				team.updateAvailability(TeamAvailability.UNAVAILABLE);
			}
			case COMPLETED -> {
				request.setStatus(EmergencyRequestStatus.RESOLVED);
				if (team.getVerification() == TeamVerification.VERIFIED) {
					team.updateAvailability(TeamAvailability.AVAILABLE);
				}
			}
			case DECLINED, CANCELLED -> {
				request.setStatus(EmergencyRequestStatus.PENDING);
				if (team.getVerification() == TeamVerification.VERIFIED) {
					team.updateAvailability(TeamAvailability.AVAILABLE);
				}
			}
		}
		requestRepository.save(request);
		rescueTeamRepository.save(team);
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
	public void broadcastStatusChange(MissionStatusChangedEvent event) {
		MissionStatusUpdateEventPayload payload = new MissionStatusUpdateEventPayload(
				event.missionId(),
				event.previousStatus(),
				event.newStatus(),
				event.actorEmail(),
				event.occurredAt()
		);
		messagingTemplate.convertAndSend("/topic/missions/" + event.missionId() + "/status", payload);
	}
}
