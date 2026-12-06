package com.example.georesq.chat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.example.georesq.common.exception.ForbiddenActionException;
import com.example.georesq.common.security.UserPrincipal;

@Component
public class MissionChatChannelInterceptor implements ChannelInterceptor {

	private static final Pattern MISSION_DEST_PATTERN = Pattern.compile(
			"^/(?:topic|app)/missions/(\\d+)/(?:chat|status)$"
	);

	private final ChatService chatService;

	public MissionChatChannelInterceptor(ChatService chatService) {
		this.chatService = chatService;
	}

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (accessor == null) {
			return message;
		}
		StompCommand command = accessor.getCommand();
		if (command != StompCommand.SUBSCRIBE && command != StompCommand.SEND) {
			return message;
		}

		String destination = accessor.getDestination();
		if (destination == null) {
			throw new ForbiddenActionException("STOMP destination is required.");
		}
		Matcher matcher = MISSION_DEST_PATTERN.matcher(destination);
		if (!matcher.matches()) {
			throw new ForbiddenActionException("Unsupported STOMP destination: " + destination);
		}

		Long missionId = Long.parseLong(matcher.group(1));
		UserPrincipal actor = extractPrincipal(accessor);
		chatService.assertAuthorizedParticipant(missionId, actor);
		return message;
	}

	private UserPrincipal extractPrincipal(StompHeaderAccessor accessor) {
		if (accessor.getUser() instanceof Authentication auth && auth.getPrincipal() instanceof UserPrincipal principal) {
			return principal;
		}
		throw new ForbiddenActionException("Authenticated session is required for mission STOMP access.");
	}
}
