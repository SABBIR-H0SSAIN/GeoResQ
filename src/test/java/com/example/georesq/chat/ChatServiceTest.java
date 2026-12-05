package com.example.georesq.chat;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.georesq.common.exception.ForbiddenActionException;
import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.mission.Mission;
import com.example.georesq.mission.MissionService;
import com.example.georesq.request.EmergencyCategory;
import com.example.georesq.request.EmergencyRequest;
import com.example.georesq.team.RescueTeam;
import com.example.georesq.user.Role;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

	@Mock
	private ChatMessageRepository chatMessageRepository;
	@Mock
	private MissionService missionService;
	@Mock
	private UserAccountRepository accountRepository;

	@Test
	void nonParticipantDeniedAccessToMissionChat() {
		ChatService chatService = new ChatService(chatMessageRepository, missionService, accountRepository);

		UserAccount citizen = mock(UserAccount.class);
		when(citizen.getId()).thenReturn(1L);
		UserAccount leader = mock(UserAccount.class);
		when(leader.getId()).thenReturn(2L);
		UserAccount admin = mock(UserAccount.class);

		Role citizenRole = mock(Role.class);
		when(citizenRole.getName()).thenReturn(RoleName.CITIZEN);
		UserAccount outsider = mock(UserAccount.class);
		when(outsider.getId()).thenReturn(99L);
		when(outsider.getEmail()).thenReturn("outsider@example.com");
		when(outsider.isEnabled()).thenReturn(true);
		when(outsider.getRoles()).thenReturn(Set.of(citizenRole));
		UserPrincipal outsiderPrincipal = new UserPrincipal(outsider);

		EmergencyRequest request = new EmergencyRequest(
				citizen, null, EmergencyCategory.MEDICAL, "Medical emergency", 1, 22.8, 89.5);
		RescueTeam team = mock(RescueTeam.class);
		when(team.getLeader()).thenReturn(leader);
		Mission mission = new Mission(request, team, admin, null);
		mission.setId(50L);

		when(missionService.findMissionOrThrow(50L)).thenReturn(mission);

		assertThatThrownBy(() -> chatService.getMissionHistory(50L, outsiderPrincipal))
				.isInstanceOf(ForbiddenActionException.class);
	}
}
