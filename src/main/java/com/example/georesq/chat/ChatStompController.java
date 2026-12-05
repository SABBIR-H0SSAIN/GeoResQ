package com.example.georesq.chat;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import com.example.georesq.chat.dto.ChatMessageResponse;
import com.example.georesq.chat.dto.SendChatMessageDto;
import com.example.georesq.common.exception.ForbiddenActionException;
import com.example.georesq.common.security.UserPrincipal;

import jakarta.validation.Valid;

@Controller
public class ChatStompController {

	private final ChatService chatService;
	private final SimpMessagingTemplate messagingTemplate;

	public ChatStompController(ChatService chatService, SimpMessagingTemplate messagingTemplate) {
		this.chatService = chatService;
		this.messagingTemplate = messagingTemplate;
	}

	@MessageMapping("/missions/{missionId}/chat")
	public void handleChatMessage(
			@DestinationVariable Long missionId,
			@Valid @Payload SendChatMessageDto payload,
			Authentication authentication
	) {
		if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal actor)) {
			throw new ForbiddenActionException("Authenticated session is required.");
		}
		ChatMessageResponse saved = chatService.saveMessage(missionId, payload, actor);
		messagingTemplate.convertAndSend("/topic/missions/" + missionId + "/chat", saved);
	}
}
