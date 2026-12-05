package com.example.georesq.chat;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

	@EntityGraph(attributePaths = {"mission", "sender"})
	List<ChatMessage> findByMissionIdOrderBySentAtAsc(Long missionId);
}
