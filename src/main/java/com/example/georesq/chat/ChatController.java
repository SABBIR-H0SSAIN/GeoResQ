package com.example.georesq.chat;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.example.georesq.chat.dto.ChatMessageResponse;
import com.example.georesq.chat.dto.SendChatMessageDto;
import com.example.georesq.common.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
public class ChatController {

	private final ChatService chatService;
	private final SimpMessagingTemplate messagingTemplate;

	public ChatController(ChatService chatService, SimpMessagingTemplate messagingTemplate) {
		this.chatService = chatService;
		this.messagingTemplate = messagingTemplate;
	}

	@GetMapping("/api/v1/missions/{id}/messages")
	public List<ChatMessageResponse> history(
			@PathVariable Long id,
			@AuthenticationPrincipal UserPrincipal actor
	) {
		return chatService.getMissionHistory(id, actor);
	}

	@PostMapping("/api/v1/missions/{id}/messages")
	public ResponseEntity<ChatMessageResponse> postMessage(
			@PathVariable Long id,
			@Valid @RequestBody SendChatMessageDto dto,
			@AuthenticationPrincipal UserPrincipal actor
	) {
		ChatMessageResponse saved = chatService.saveMessage(id, dto, actor);
		messagingTemplate.convertAndSend("/topic/missions/" + id + "/chat", saved);
		return ResponseEntity.status(HttpStatus.CREATED).body(saved);
	}
}
