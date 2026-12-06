package com.example.georesq.team;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.example.georesq.user.UserAccount;

@Entity
@Table(name = "rescue_teams")
public class RescueTeam {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "leader_id", nullable = false, unique = true)
    private UserAccount leader;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 120)
    private String contact;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal baseLatitude;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal baseLongitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TeamVerification verification = TeamVerification.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TeamAvailability availability = TeamAvailability.UNAVAILABLE;

    @Version
    private Long version;

    protected RescueTeam() {
    }

    RescueTeam(UserAccount leader, TeamProfile profile) {
        this.leader = leader;
        updateProfile(profile);
    }

    void updateProfile(TeamProfile profile) {
        name = profile.name().strip();
        contact = profile.contact().strip();
        baseLatitude = profile.baseLatitude();
        baseLongitude = profile.baseLongitude();
        if (verification == TeamVerification.REJECTED) {
            verification = TeamVerification.PENDING;
        }
    }

    void review(TeamVerification decision) {
        verification = decision;
    }

    public void updateAvailability(TeamAvailability newAvailability) {
        availability = newAvailability;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getLeader() {
        return leader;
    }

    public String getName() {
        return name;
    }

    public String getContact() {
        return contact;
    }

    public BigDecimal getBaseLatitude() {
        return baseLatitude;
    }

    public BigDecimal getBaseLongitude() {
        return baseLongitude;
    }

    public TeamVerification getVerification() {
        return verification;
    }

    public TeamAvailability getAvailability() {
        return availability;
    }

    public Long getVersion() {
        return version;
    }
}
