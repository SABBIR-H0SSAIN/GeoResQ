package com.example.georesq.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import com.example.georesq.common.exception.ForbiddenActionException;
import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.user.Role;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;

@ExtendWith(MockitoExtension.class)
class MissionChatChannelInterceptorTest {

	@Mock
	private ChatService chatService;
	@Mock
	private MessageChannel channel;

	@Test
	void blocksUnauthorizedSubscribeToMissionTopic() {
		MissionChatChannelInterceptor interceptor = new MissionChatChannelInterceptor(chatService);
		UserPrincipal principal = principalWithRole(99L, "outsider@example.com", RoleName.CITIZEN);

		StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
		accessor.setDestination("/topic/missions/50/chat");
		accessor.setUser(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
		Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

		doThrow(new ForbiddenActionException("Denied"))
				.when(chatService).assertAuthorizedParticipant(50L, principal);

		assertThatThrownBy(() -> interceptor.preSend(message, channel))
				.isInstanceOf(ForbiddenActionException.class);
	}

	@Test
	void allowsAuthorizedSendToMissionAppDestination() {
		MissionChatChannelInterceptor interceptor = new MissionChatChannelInterceptor(chatService);
		UserPrincipal principal = principalWithRole(1L, "citizen@example.com", RoleName.CITIZEN);

		StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SEND);
		accessor.setDestination("/app/missions/50/chat");
		accessor.setUser(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
		Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

		Message<?> result = interceptor.preSend(message, channel);
		assertThat(result).isSameAs(message);
		verify(chatService).assertAuthorizedParticipant(50L, principal);
	}

	private UserPrincipal principalWithRole(long id, String email, RoleName roleName) {
		Role role = mock(Role.class);
		when(role.getName()).thenReturn(roleName);
		UserAccount account = mock(UserAccount.class);
		when(account.getId()).thenReturn(id);
		when(account.getEmail()).thenReturn(email);
		when(account.isEnabled()).thenReturn(true);
		when(account.getRoles()).thenReturn(Set.of(role));
		return new UserPrincipal(account);
	}
}
