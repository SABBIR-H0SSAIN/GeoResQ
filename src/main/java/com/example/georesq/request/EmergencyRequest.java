package com.example.georesq.request;

import java.time.Instant;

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
@Table(name = "emergency_requests")
public class EmergencyRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "citizen_id", nullable = false)
	private UserAccount citizen;

	@Column(name = "alert_id")
	private Long alertId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private EmergencyCategory category;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String description;

	@Column(name = "people_count", nullable = false)
	private int peopleCount;

	@Column(nullable = false)
	private double latitude;

	@Column(nullable = false)
	private double longitude;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 24)
	private EmergencyRequestStatus status = EmergencyRequestStatus.PENDING;

	@Version
	@Column(nullable = false)
	private long version;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt = Instant.now();

	protected EmergencyRequest() {
	}

	public EmergencyRequest(
			UserAccount citizen,
			Long alertId,
			EmergencyCategory category,
			String description,
			int peopleCount,
			double latitude,
			double longitude
	) {
		this.citizen = citizen;
		this.alertId = alertId;
		this.category = category;
		this.description = description;
		this.peopleCount = peopleCount;
		this.latitude = latitude;
		this.longitude = longitude;
		this.status = EmergencyRequestStatus.PENDING;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public UserAccount getCitizen() {
		return citizen;
	}

	public Long getAlertId() {
		return alertId;
	}

	public void setAlertId(Long alertId) {
		this.alertId = alertId;
	}

	public EmergencyCategory getCategory() {
		return category;
	}

	public void setCategory(EmergencyCategory category) {
		this.category = category;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public int getPeopleCount() {
		return peopleCount;
	}

	public void setPeopleCount(int peopleCount) {
		this.peopleCount = peopleCount;
	}

	public double getLatitude() {
		return latitude;
	}

	public void setLatitude(double latitude) {
		this.latitude = latitude;
	}

	public double getLongitude() {
		return longitude;
	}

	public void setLongitude(double longitude) {
		this.longitude = longitude;
	}

	public EmergencyRequestStatus getStatus() {
		return status;
	}

	public void setStatus(EmergencyRequestStatus status) {
		this.status = status;
		this.updatedAt = Instant.now();
	}

	public long getVersion() {
		return version;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public boolean isOwnedBy(long accountId) {
		return citizen != null && citizen.getId() != null && citizen.getId().equals(accountId);
	}
}
