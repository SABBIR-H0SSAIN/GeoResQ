package com.example.georesq.team;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RescueTeamRepository extends JpaRepository<RescueTeam, Long> {
    Optional<RescueTeam> findByLeader_Id(long leaderId);

    long countByVerification(TeamVerification verification);
    @EntityGraph(attributePaths = "leader")
    List<RescueTeam> findByVerificationAndAvailability(
            TeamVerification verification,
            TeamAvailability availability
    );
}
