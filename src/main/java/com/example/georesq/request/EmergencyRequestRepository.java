package com.example.georesq.request;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmergencyRequestRepository extends JpaRepository<EmergencyRequest, Long> {

	@EntityGraph(attributePaths = "citizen")
	List<EmergencyRequest> findByCitizenIdOrderByCreatedAtDesc(Long citizenId);

	@EntityGraph(attributePaths = "citizen")
	List<EmergencyRequest> findAllByOrderByCreatedAtDesc();

	@EntityGraph(attributePaths = "citizen")
	List<EmergencyRequest> findByStatusOrderByCreatedAtAsc(EmergencyRequestStatus status);

	@EntityGraph(attributePaths = "citizen")
	List<EmergencyRequest> findByStatusInOrderByCreatedAtDesc(Collection<EmergencyRequestStatus> statuses);

	long countByStatus(EmergencyRequestStatus status);
}
