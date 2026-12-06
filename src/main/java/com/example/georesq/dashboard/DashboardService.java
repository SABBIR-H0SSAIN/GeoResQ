package com.example.georesq.dashboard;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.georesq.alert.AlertStatus;
import com.example.georesq.alert.DisasterAlertRepository;
import com.example.georesq.announcement.AnnouncementRepository;
import com.example.georesq.team.RescueTeamRepository;
import com.example.georesq.team.TeamVerification;

@Service
@Transactional(readOnly = true)
public class DashboardService {
    private final DisasterAlertRepository alerts;
    private final AnnouncementRepository announcements;
    private final RescueTeamRepository teams;

    public DashboardService(DisasterAlertRepository alerts, AnnouncementRepository announcements,
            RescueTeamRepository teams) {
        this.alerts = alerts;
        this.announcements = announcements;
        this.teams = teams;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public DashboardSummaryResponse summary() {
        return new DashboardSummaryResponse(
                alerts.countByStatus(AlertStatus.ACTIVE),
                alerts.countByStatus(AlertStatus.DRAFT),
                alerts.countByStatus(AlertStatus.RESOLVED),
                announcements.countByPublishedTrue(),
                teams.count(),
                teams.countByVerification(TeamVerification.VERIFIED),
                teams.countByVerification(TeamVerification.PENDING));
    }
}
