package com.example.georesq.team;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccountRepository;

@Service
@Transactional(readOnly = true)
@PreAuthorize("hasRole('RESCUE_TEAM')")
class RescueTeamService {
    private final RescueTeamRepository teams;
    private final UserAccountRepository accounts;

    RescueTeamService(RescueTeamRepository teams, UserAccountRepository accounts) {
        this.teams = teams;
        this.accounts = accounts;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'RESCUE_TEAM')")
    public List<TeamResponse> list(UserPrincipal principal) {
        if (principal.hasRole(RoleName.ADMIN)) {
            return teams.findAll(Sort.by("verification", "name", "id")).stream().map(TeamResponse::from).toList();
        }
        return ownedTeam(principal).map(TeamResponse::from).stream().toList();
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'RESCUE_TEAM')")
    public TeamResponse detail(long id, UserPrincipal principal) {
        RescueTeam team = find(id);
        if (!principal.hasRole(RoleName.ADMIN)) {
            requireOwner(team, principal);
        }
        return TeamResponse.from(team);
    }

    public Optional<TeamResponse> mine(UserPrincipal principal) {
        return ownedTeam(principal).map(TeamResponse::from);
    }

    @Transactional
    public TeamResponse register(UserPrincipal principal, TeamProfile profile) {
        if (ownedTeam(principal).isPresent()) {
            throw conflict("This account already has a rescue-team profile.");
        }

        try {
            RescueTeam team = new RescueTeam(accounts.getReferenceById(principal.accountId()), profile);
            return TeamResponse.from(teams.saveAndFlush(team));
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && "uq_rescue_teams_leader".equals(violation.getConstraintName())) {
                throw conflict("This account already has a rescue-team profile.");
            }
            throw exception;
        }
    }

    @Transactional
    public TeamResponse update(long id, UserPrincipal principal, TeamProfile profile, Long version) {
        RescueTeam team = findOwned(id, principal);
        requireCurrentVersion(team, version, "This profile changed. Reload the latest profile before saving.");
        team.updateProfile(profile);
        flush();
        return TeamResponse.from(team);
    }

    @Transactional
    public TeamResponse availability(long id, UserPrincipal principal, TeamAvailability availability) {
        RescueTeam team = findOwned(id, principal);
        if (team.getVerification() != TeamVerification.VERIFIED) {
            throw conflict("Only verified teams can change availability.");
        }
        team.updateAvailability(availability);
        flush();
        return TeamResponse.from(team);
    }

    @Transactional
    public void withdraw(long id, UserPrincipal principal) {
        RescueTeam team = findOwned(id, principal);
        if (team.getVerification() == TeamVerification.VERIFIED) {
            throw conflict("A verified profile cannot be withdrawn. Set the team to unavailable instead.");
        }
        teams.delete(team);
        flush();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public TeamResponse review(long id, TeamVerification decision, Long version) {
        if (decision == TeamVerification.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose VERIFIED or REJECTED.");
        }

        RescueTeam team = find(id);
        if (team.getVerification() != TeamVerification.PENDING) {
            throw conflict("Only pending rescue-team profiles can be reviewed.");
        }
        requireCurrentVersion(team, version, "This profile changed. Review the current details before submitting a decision.");
        team.review(decision);
        flush();
        return TeamResponse.from(team);
    }

    private Optional<RescueTeam> ownedTeam(UserPrincipal principal) {
        return teams.findByLeader_Id(principal.accountId());
    }

    private RescueTeam findOwned(long id, UserPrincipal principal) {
        RescueTeam team = find(id);
        requireOwner(team, principal);
        return team;
    }

    private RescueTeam find(long id) {
        return teams.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rescue team not found."));
    }

    private void requireOwner(RescueTeam team, UserPrincipal principal) {
        if (team.getLeader().getId() != principal.accountId()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This profile belongs to another team.");
        }
    }

    private void requireCurrentVersion(RescueTeam team, Long version, String message) {
        if (version != null && !Objects.equals(version, team.getVersion())) {
            throw conflict(message);
        }
    }

    private void flush() {
        try {
            teams.flush();
        } catch (OptimisticLockingFailureException exception) {
            throw conflict("This profile changed. Reload the latest details and try again.");
        }
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
