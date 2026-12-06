package com.example.georesq.chat;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.georesq.chat.dto.ChatMessageResponse;
import com.example.georesq.common.exception.ForbiddenActionException;
import com.example.georesq.common.exception.GlobalExceptionHandler;
import com.example.georesq.common.security.SecurityConfiguration;
import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.user.Role;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;

@WebMvcTest(ChatController.class)
@Import({SecurityConfiguration.class, GlobalExceptionHandler.class})
class ChatControllerIT {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ChatService chatService;

	@MockitoBean
	private UserDetailsService userDetailsService;

    @MockitoBean
    private SimpMessagingTemplate messagingTemplate;

    @Test
    void httpFallbackAlsoDeliversTheSavedMessageToLiveSubscribers() throws Exception {
        UserPrincipal principal = principalWithRole(1L, "citizen@example.com", RoleName.CITIZEN);
        var saved = new ChatMessageResponse(1L, 10L, 1L, "Citizen", "citizen@example.com", "Test reply", Instant.now());
        when(chatService.saveMessage(eq(10L), any(), any())).thenReturn(saved);

        mockMvc.perform(post("/api/v1/missions/10/messages").with(user(principal)).with(csrf())
                        .contentType(APPLICATION_JSON).content("{\"content\":\"Test reply\"}"))
                .andExpect(status().isCreated());
        verify(messagingTemplate).convertAndSend("/topic/missions/10/chat", saved);
    }

	@Test
	void authorizedParticipantGetsChatHistory() throws Exception {
		UserPrincipal principal = principalWithRole(1L, "citizen@example.com", RoleName.CITIZEN);
		when(chatService.getMissionHistory(eq(10L), any())).thenReturn(List.of(
				new ChatMessageResponse(1L, 10L, 1L, "Citizen", "citizen@example.com",
						"We are on the roof.", Instant.now())
		));

		mockMvc.perform(get("/api/v1/missions/10/messages").with(user(principal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].content").value("We are on the roof."));
	}

	@Test
	void unauthorizedUserGets403ForChatHistory() throws Exception {
		UserPrincipal principal = principalWithRole(99L, "outsider@example.com", RoleName.CITIZEN);
		when(chatService.getMissionHistory(eq(10L), any()))
				.thenThrow(new ForbiddenActionException("Only mission participants and admins can access this conversation."));

		mockMvc.perform(get("/api/v1/missions/10/messages").with(user(principal)))
				.andExpect(status().isForbidden());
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
