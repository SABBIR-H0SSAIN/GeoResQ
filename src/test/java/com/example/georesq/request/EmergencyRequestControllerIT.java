package com.example.georesq.request;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.georesq.common.exception.GlobalExceptionHandler;
import com.example.georesq.common.security.SecurityConfiguration;
import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.request.dto.EmergencyRequestResponse;
import com.example.georesq.user.Role;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;

@WebMvcTest(EmergencyRequestController.class)
@Import({SecurityConfiguration.class, GlobalExceptionHandler.class})
class EmergencyRequestControllerIT {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private EmergencyRequestService requestService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	@Test
	void anonymousRequestSubmissionReturns401() throws Exception {
		mockMvc.perform(post("/api/v1/requests")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"category":"FLOOD_RESCUE","description":"Need urgent boat rescue.","peopleCount":3,"latitude":22.84,"longitude":89.54}
								"""))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void citizenSubmitsRequestReturns201() throws Exception {
		Role citizenRole = mock(Role.class);
		when(citizenRole.getName()).thenReturn(RoleName.CITIZEN);
		UserAccount citizen = mock(UserAccount.class);
		when(citizen.getId()).thenReturn(1L);
		when(citizen.getEmail()).thenReturn("c1@example.com");
		when(citizen.isEnabled()).thenReturn(true);
		when(citizen.getRoles()).thenReturn(Set.of(citizenRole));
		UserPrincipal principal = new UserPrincipal(citizen);

		when(requestService.create(any(), any())).thenReturn(new EmergencyRequestResponse(
				10L, 1L, "Citizen One", null, EmergencyCategory.FLOOD_RESCUE,
				"Need urgent boat rescue.", 3, 22.84, 89.54,
				EmergencyRequestStatus.PENDING, Instant.now(), Instant.now()
		));

		mockMvc.perform(post("/api/v1/requests")
						.with(user(principal))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"category":"FLOOD_RESCUE","description":"Need urgent boat rescue.","peopleCount":3,"latitude":22.84,"longitude":89.54}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(10))
				.andExpect(jsonPath("$.status").value("PENDING"));
	}
}
