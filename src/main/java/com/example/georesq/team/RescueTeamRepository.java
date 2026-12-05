package com.example.georesq.team;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RescueTeamRepository extends JpaRepository<RescueTeam, Long> {
    Optional<RescueTeam> findByLeader_Id(long leaderId);

    long countByVerification(TeamVerification verification);
}
