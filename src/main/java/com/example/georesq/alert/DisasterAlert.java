package com.example.georesq.alert;

import java.math.BigDecimal;
import java.time.Instant;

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
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.example.georesq.user.UserAccount;

@Entity
@Table(name = "disaster_alerts")
public class DisasterAlert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creator_id", nullable = false)
    private UserAccount creator;

    @Column(nullable = false, length = 160)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "disaster_type", nullable = false, length = 32)
    private DisasterType disasterType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AlertSeverity severity;

    @Column(nullable = false, length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "zone_type", nullable = false, length = 16)
    private ZoneType zoneType;

    @Column(name = "center_latitude", nullable = false, precision = 9, scale = 6)
    private BigDecimal centerLatitude;

    @Column(name = "center_longitude", nullable = false, precision = 9, scale = 6)
    private BigDecimal centerLongitude;

    @Column(name = "radius_meters", nullable = false)
    private double radiusMeters;

    @Column(name = "warning_buffer_meters", nullable = false)
    private double warningBufferMeters;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AlertStatus status = AlertStatus.DRAFT;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected DisasterAlert() {
    }

    DisasterAlert(UserAccount creator, AlertRequest request, Instant now) {
        this.creator = creator;
        this.createdAt = now;
        applyDetails(request, now);
    }

    void applyDetails(AlertRequest request, Instant now) {
        this.title = request.title().strip();
        this.disasterType = request.disasterType();
        this.severity = request.severity();
        this.description = request.description().strip();
        this.zoneType = request.zoneType();
        this.centerLatitude = request.centerLatitude();
        this.centerLongitude = request.centerLongitude();
        this.radiusMeters = request.radiusMeters();
        this.warningBufferMeters = request.warningBufferMeters();
        this.updatedAt = now;
    }

    void publish(Instant now) {
        this.status = AlertStatus.ACTIVE;
        this.publishedAt = now;
        this.updatedAt = now;
    }

    void resolve(Instant now) {
        this.status = AlertStatus.RESOLVED;
        this.resolvedAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getCreator() {
        return creator;
    }

    public String getTitle() {
        return title;
    }

    public DisasterType getDisasterType() {
        return disasterType;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public String getDescription() {
        return description;
    }

    public ZoneType getZoneType() {
        return zoneType;
    }

    public BigDecimal getCenterLatitude() {
        return centerLatitude;
    }

    public BigDecimal getCenterLongitude() {
        return centerLongitude;
    }

    public double getRadiusMeters() {
        return radiusMeters;
    }

    public double getWarningBufferMeters() {
        return warningBufferMeters;
    }

    public AlertStatus getStatus() {
        return status;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}
