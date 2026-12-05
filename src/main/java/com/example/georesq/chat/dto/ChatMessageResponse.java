package com.example.georesq.chat.dto;

import java.time.Instant;

import com.example.georesq.chat.ChatMessage;

public record ChatMessageResponse(
		Long id,
		Long missionId,
		Long senderId,
		String senderName,
		String senderEmail,
		String content,
		Instant sentAt
) {

	public static ChatMessageResponse from(ChatMessage message) {
		return new ChatMessageResponse(
				message.getId(),
				message.getMission().getId(),
				message.getSender().getId(),
				message.getSender().getFullName(),
				message.getSender().getEmail(),
				message.getContent(),
				message.getSentAt()
		);
	}
}
