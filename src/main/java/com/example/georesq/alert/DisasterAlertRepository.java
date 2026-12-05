package com.example.georesq.alert;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DisasterAlertRepository extends JpaRepository<DisasterAlert, Long> {
    List<DisasterAlert> findByStatusOrderByPublishedAtDescIdDesc(AlertStatus status);

    Optional<DisasterAlert> findByIdAndStatus(Long id, AlertStatus status);

    long countByStatus(AlertStatus status);
}
