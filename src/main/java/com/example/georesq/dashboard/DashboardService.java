package com.example.georesq.dashboard;

import java.util.Arrays;
import java.util.List;

import com.example.georesq.mission.MissionRepository;
import com.example.georesq.mission.MissionStatus;
import com.example.georesq.request.EmergencyRequestRepository;
import com.example.georesq.request.EmergencyRequestStatus;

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

    private final EmergencyRequestRepository requests;
    private final MissionRepository missions;

    public DashboardService(DisasterAlertRepository alerts, AnnouncementRepository announcements,
            RescueTeamRepository teams, EmergencyRequestRepository requests, MissionRepository missions) {
        this.alerts = alerts;
        this.announcements = announcements;
        this.teams = teams;
        this.requests = requests;
        this.missions = missions;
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
                teams.countByVerification(TeamVerification.PENDING),
                requests.countByStatus(EmergencyRequestStatus.PENDING),
                missions.countByStatusIn(Arrays.stream(MissionStatus.values()).filter(status -> !status.isTerminal()).toList()),
                missions.countByStatusIn(List.of(MissionStatus.COMPLETED)));
    }
}
