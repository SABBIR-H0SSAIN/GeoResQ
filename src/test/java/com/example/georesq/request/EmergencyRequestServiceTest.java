package com.example.georesq.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.georesq.common.exception.ConflictException;
import com.example.georesq.common.exception.ForbiddenActionException;
import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.request.dto.CreateEmergencyRequestDto;
import com.example.georesq.request.dto.EmergencyRequestResponse;
import com.example.georesq.request.dto.UpdateEmergencyRequestDto;
import com.example.georesq.user.Role;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class EmergencyRequestServiceTest {

	@Mock
	private EmergencyRequestRepository requestRepository;

	@Mock
	private UserAccountRepository accountRepository;

	private EmergencyRequestService service;
	private UserAccount citizen;
	private UserPrincipal citizenPrincipal;
	private UserPrincipal otherCitizenPrincipal;

	@BeforeEach
	void setUp() {
		service = new EmergencyRequestService(requestRepository, accountRepository);
		Role citizenRole = mock(Role.class);
		when(citizenRole.getName()).thenReturn(RoleName.CITIZEN);

		citizen = mock(UserAccount.class);
		when(citizen.getId()).thenReturn(1L);
		when(citizen.getFullName()).thenReturn("Citizen One");
		when(citizen.getEmail()).thenReturn("c1@example.com");
		when(citizen.isEnabled()).thenReturn(true);
		when(citizen.getRoles()).thenReturn(Set.of(citizenRole));
		citizenPrincipal = new UserPrincipal(citizen);

		UserAccount otherCitizen = mock(UserAccount.class);
		when(otherCitizen.getId()).thenReturn(2L);
		when(otherCitizen.getEmail()).thenReturn("c2@example.com");
		when(otherCitizen.isEnabled()).thenReturn(true);
		when(otherCitizen.getRoles()).thenReturn(Set.of(citizenRole));
		otherCitizenPrincipal = new UserPrincipal(otherCitizen);
	}

	@Test
	void createStartsInPendingStatus() {
		when(accountRepository.findById(1L)).thenReturn(Optional.of(citizen));
		when(requestRepository.save(any(EmergencyRequest.class))).thenAnswer(inv -> {
			EmergencyRequest req = inv.getArgument(0);
			req.setId(10L);
			return req;
		});

		EmergencyRequestResponse response = service.create(
				new CreateEmergencyRequestDto(null, EmergencyCategory.FLOOD_RESCUE,
						"Water rising inside ground floor.", 4, 22.84, 89.54),
				citizenPrincipal
		);

		assertThat(response.id()).isEqualTo(10L);
		assertThat(response.status()).isEqualTo(EmergencyRequestStatus.PENDING);
	}

	@Test
	void getByIdDeniesNonOwnerCitizen() {
		EmergencyRequest request = new EmergencyRequest(
				citizen, null, EmergencyCategory.MEDICAL, "Need urgent medical evacuation.", 1, 22.84, 89.54);
		request.setId(15L);
		when(requestRepository.findById(15L)).thenReturn(Optional.of(request));

		assertThatThrownBy(() -> service.getById(15L, otherCitizenPrincipal))
				.isInstanceOf(ForbiddenActionException.class);
	}

	@Test
	void updateBlockedAfterAssignment() {
		EmergencyRequest request = new EmergencyRequest(
				citizen, null, EmergencyCategory.TRAPPED, "Trapped on roof after storm.", 2, 22.84, 89.54);
		request.setId(20L);
		request.setStatus(EmergencyRequestStatus.ASSIGNED);
		when(requestRepository.findById(20L)).thenReturn(Optional.of(request));

		UpdateEmergencyRequestDto dto = new UpdateEmergencyRequestDto(
				null, EmergencyCategory.TRAPPED, "Updated details after assignment.", 3, 22.85, 89.55);

		assertThatThrownBy(() -> service.update(20L, dto, citizenPrincipal))
				.isInstanceOf(ConflictException.class);
	}
}
