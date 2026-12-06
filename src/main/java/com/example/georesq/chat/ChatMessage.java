package com.example.georesq.chat;

import java.time.Instant;

import com.example.georesq.mission.Mission;
import com.example.georesq.user.UserAccount;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "mission_id", nullable = false)
	private Mission mission;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "sender_id", nullable = false)
	private UserAccount sender;

	@Column(nullable = false, length = 1000)
	private String content;

	@Column(name = "sent_at", nullable = false, updatable = false)
	private Instant sentAt = Instant.now();

	protected ChatMessage() {
	}

	public ChatMessage(Mission mission, UserAccount sender, String content) {
		this.mission = mission;
		this.sender = sender;
		this.content = content;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Mission getMission() {
		return mission;
	}

	public UserAccount getSender() {
		return sender;
	}

	public String getContent() {
		return content;
	}

	public Instant getSentAt() {
		return sentAt;
	}
}
