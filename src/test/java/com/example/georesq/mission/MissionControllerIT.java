package com.example.georesq.mission;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.georesq.common.exception.ForbiddenActionException;
import com.example.georesq.common.exception.GlobalExceptionHandler;
import com.example.georesq.common.exception.InvalidStateTransitionException;
import com.example.georesq.common.security.SecurityConfiguration;
import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.user.Role;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;

@WebMvcTest(MissionController.class)
@Import({SecurityConfiguration.class, GlobalExceptionHandler.class})
class MissionControllerIT {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private MissionService missionService;

	@MockitoBean
	private UserDetailsService userDetailsService;

	@Test
	void citizenCannotAssignMissionReturns403() throws Exception {
		UserPrincipal principal = principalWithRole(1L, "citizen@example.com", RoleName.CITIZEN);
		when(missionService.assignMission(any(), any()))
				.thenThrow(new ForbiddenActionException("Admin role is required."));

		mockMvc.perform(post("/api/v1/missions")
						.with(user(principal))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"requestId":1,"teamId":2,"notes":"Assign"}
								"""))
				.andExpect(status().isForbidden());
	}

	@Test
	void invalidMissionTransitionReturns409() throws Exception {
		UserPrincipal principal = principalWithRole(2L, "leader@example.com", RoleName.RESCUE_TEAM);
		when(missionService.updateStatus(eq(5L), any(), any()))
				.thenThrow(new InvalidStateTransitionException("Cannot transition mission from ASSIGNED to COMPLETED."));

		mockMvc.perform(patch("/api/v1/missions/5/status")
						.with(user(principal))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"COMPLETED","notes":"Skipping steps"}
								"""))
				.andExpect(status().isConflict());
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
