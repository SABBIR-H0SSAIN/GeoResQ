package com.example.georesq.dashboard;

public record DashboardSummaryResponse(
        long activeAlerts,
        long draftAlerts,
        long resolvedAlerts,
        long publishedAnnouncements,
        long totalTeams,
        long verifiedTeams,
        long pendingTeams,
        long pendingRequests,
        long activeMissions,
        long completedMissions) {
}
