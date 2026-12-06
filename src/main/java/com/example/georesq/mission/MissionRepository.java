package com.example.georesq.mission;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MissionRepository extends JpaRepository<Mission, Long> {

	@Override
	@EntityGraph(attributePaths = {"request", "request.citizen", "team", "team.leader"})
	Optional<Mission> findById(Long id);

	@EntityGraph(attributePaths = {"request", "request.citizen", "team", "team.leader"})
	List<Mission> findAllByOrderByAssignedAtDesc();

	@EntityGraph(attributePaths = {"request", "request.citizen", "team", "team.leader"})
	List<Mission> findByTeamLeaderIdOrderByAssignedAtDesc(Long leaderId);

	@EntityGraph(attributePaths = {"request", "request.citizen", "team", "team.leader"})
	List<Mission> findByTeamLeaderIdAndStatusInOrderByAssignedAtDesc(
			Long leaderId,
			Collection<MissionStatus> statuses
	);

	@EntityGraph(attributePaths = {"request", "request.citizen", "team", "team.leader"})
	List<Mission> findByRequestCitizenIdOrderByAssignedAtDesc(Long citizenId);

	Optional<Mission> findFirstByRequestIdOrderByAssignedAtDescIdDesc(Long requestId);

	boolean existsByRequestIdAndStatusIn(Long requestId, Collection<MissionStatus> statuses);

	boolean existsByTeamIdAndStatusIn(Long teamId, Collection<MissionStatus> statuses);

	long countByStatusIn(Collection<MissionStatus> statuses);
}
