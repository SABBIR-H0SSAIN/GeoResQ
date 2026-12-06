package com.example.georesq.team;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class RescueTeamServiceTests {
    private static final long TEAM_ID = 42L;
    private static final long LEADER_ID = 24L;
    private static final TeamProfile PROFILE = new TeamProfile("Flood Response Team", "team@example.test",
            new BigDecimal("22.845641"), new BigDecimal("89.540328"));

    @Mock
    private RescueTeamRepository teams;

    @Mock
    private UserAccountRepository accounts;

    @Mock
    private UserAccount leader;

    @Mock
    private UserPrincipal principal;

    private RescueTeamService service;

    @BeforeEach
    void setUp() {
        service = new RescueTeamService(teams, accounts);
    }

    @Test
    void newTeamProfileStartsPendingAndUnavailable() {
        given(principal.accountId()).willReturn(LEADER_ID);
        given(leader.getId()).willReturn(LEADER_ID);
        given(teams.findByLeader_Id(LEADER_ID)).willReturn(Optional.empty());
        given(accounts.getReferenceById(LEADER_ID)).willReturn(leader);
        given(teams.saveAndFlush(any(RescueTeam.class)))
                .willAnswer(invocation -> persisted(invocation.getArgument(0)));

        TeamResponse created = service.register(principal, PROFILE);

        assertThat(created.leaderId()).isEqualTo(LEADER_ID);
        assertThat(created.verification()).isEqualTo(TeamVerification.PENDING);
        assertThat(created.availability()).isEqualTo(TeamAvailability.UNAVAILABLE);
    }

    @Test
    void verificationApprovesAPendingTeamWithoutMakingItAvailable() {
        given(leader.getId()).willReturn(LEADER_ID);
        RescueTeam pending = persisted(new RescueTeam(leader, PROFILE));
        given(teams.findById(TEAM_ID)).willReturn(Optional.of(pending));

        TeamResponse reviewed = service.review(TEAM_ID, TeamVerification.VERIFIED, 0L);

        assertThat(reviewed.verification()).isEqualTo(TeamVerification.VERIFIED);
        assertThat(reviewed.availability()).isEqualTo(TeamAvailability.UNAVAILABLE);
        verify(teams).flush();
    }

    @Test
    void nonOwnerCannotEditATeamProfile() {
        given(principal.accountId()).willReturn(LEADER_ID + 1);
        given(leader.getId()).willReturn(LEADER_ID);
        RescueTeam pending = persisted(new RescueTeam(leader, PROFILE));
        given(teams.findById(TEAM_ID)).willReturn(Optional.of(pending));
        var changed = new TeamProfile("Replacement name", "replacement@example.test",
                PROFILE.baseLatitude(), PROFILE.baseLongitude());

        assertThatThrownBy(() -> service.update(TEAM_ID, principal, changed, 0L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThat(pending.getName()).isEqualTo(PROFILE.name());
        verify(teams, never()).flush();
    }

    private static RescueTeam persisted(RescueTeam team) {
        ReflectionTestUtils.setField(team, "id", TEAM_ID);
        ReflectionTestUtils.setField(team, "version", 0L);
        return team;
    }
}
