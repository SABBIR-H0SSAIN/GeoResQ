package com.example.georesq.mission;

import java.time.Instant;

import com.example.georesq.request.EmergencyRequest;
import com.example.georesq.team.RescueTeam;
import com.example.georesq.team.TeamAvailability;
import com.example.georesq.user.UserAccount;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "missions")
public class Mission {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "request_id", nullable = false)
	private EmergencyRequest request;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "team_id", nullable = false)
	private RescueTeam team;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "assigned_by_id", nullable = false)
	private UserAccount assignedBy;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 24)
	private MissionStatus status = MissionStatus.ASSIGNED;

	@Enumerated(EnumType.STRING)
	@Column(name = "previous_team_availability", nullable = false, length = 16)
	private TeamAvailability previousTeamAvailability = TeamAvailability.AVAILABLE;

	@Column(length = 500)
	private String notes;

	@Version
	@Column(nullable = false)
	private long version;

	@Column(name = "assigned_at", nullable = false, updatable = false)
	private Instant assignedAt = Instant.now();

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt = Instant.now();

	@Column(name = "completed_at")
	private Instant completedAt;

	protected Mission() {
	}

	public Mission(EmergencyRequest request, RescueTeam team, UserAccount assignedBy, String notes) {
		this.request = request;
		this.team = team;
		this.assignedBy = assignedBy;
		this.notes = notes;
		this.status = MissionStatus.ASSIGNED;
		this.previousTeamAvailability = team != null && team.getAvailability() != null
				? team.getAvailability()
				: TeamAvailability.UNAVAILABLE;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}

	public void transitionTo(MissionStatus targetStatus, String note) {
		MissionStatus next = MissionState.fromStatus(this.status).transitionTo(targetStatus);
		this.status = next;
		if (note != null && !note.isBlank()) {
			this.notes = note.trim();
		}
		this.updatedAt = Instant.now();
		if (next.isTerminal()) {
			this.completedAt = this.updatedAt;
		}
	}

	public boolean isParticipant(long accountId) {
		boolean isCitizen = request != null && request.isOwnedBy(accountId);
		boolean isTeamLeader = team != null
				&& team.getLeader() != null
				&& team.getLeader().getId() != null
				&& team.getLeader().getId().equals(accountId);
		return isCitizen || isTeamLeader;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public EmergencyRequest getRequest() {
		return request;
	}

	public RescueTeam getTeam() {
		return team;
	}

	public UserAccount getAssignedBy() {
		return assignedBy;
	}

	public MissionStatus getStatus() {
		return status;
	}

	public TeamAvailability getPreviousTeamAvailability() {
		return previousTeamAvailability;
	}

	public String getNotes() {
		return notes;
	}

	public long getVersion() {
		return version;
	}

	public Instant getAssignedAt() {
		return assignedAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public Instant getCompletedAt() {
		return completedAt;
	}
}
