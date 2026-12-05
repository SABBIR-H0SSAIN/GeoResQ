package com.example.georesq.chat;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.georesq.chat.dto.ChatMessageResponse;
import com.example.georesq.chat.dto.SendChatMessageDto;
import com.example.georesq.common.exception.ForbiddenActionException;
import com.example.georesq.common.exception.ResourceNotFoundException;
import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.mission.Mission;
import com.example.georesq.mission.MissionService;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

@Service
public class ChatService {

	private final ChatMessageRepository chatMessageRepository;
	private final MissionService missionService;
	private final UserAccountRepository accountRepository;

	public ChatService(
			ChatMessageRepository chatMessageRepository,
			MissionService missionService,
			UserAccountRepository accountRepository
	) {
		this.chatMessageRepository = chatMessageRepository;
		this.missionService = missionService;
		this.accountRepository = accountRepository;
	}

	@Transactional(readOnly = true)
	public List<ChatMessageResponse> getMissionHistory(Long missionId, UserPrincipal actor) {
		assertAuthorizedParticipant(missionId, actor);
		return chatMessageRepository.findByMissionIdOrderBySentAtAsc(missionId)
				.stream()
				.map(ChatMessageResponse::from)
				.toList();
	}

	@Transactional
	public ChatMessageResponse saveMessage(Long missionId, SendChatMessageDto dto, UserPrincipal actor) {
		Mission mission = assertAuthorizedParticipant(missionId, actor);
		UserAccount sender = accountRepository.findById(actor.accountId())
				.orElseThrow(() -> new ResourceNotFoundException("Sender account not found."));
		ChatMessage saved = chatMessageRepository.save(new ChatMessage(mission, sender, dto.content().trim()));
		return ChatMessageResponse.from(saved);
	}

	@Transactional(readOnly = true)
	public Mission assertAuthorizedParticipant(Long missionId, UserPrincipal actor) {
		if (actor == null) {
			throw new ForbiddenActionException("Authentication is required to access mission chat.");
		}
		Mission mission = missionService.findMissionOrThrow(missionId);
		if (actor.hasRole(RoleName.ADMIN) || mission.isParticipant(actor.accountId())) {
			return mission;
		}
		throw new ForbiddenActionException("Only mission participants and admins can access this conversation.");
	}
}
