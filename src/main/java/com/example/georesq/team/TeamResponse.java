package com.example.georesq.team;

import java.math.BigDecimal;

record TeamResponse(long id, long leaderId, String name, String contact, BigDecimal baseLatitude,
                    BigDecimal baseLongitude, TeamVerification verification, TeamAvailability availability,
                    long version) {
    static TeamResponse from(RescueTeam team) {
        return new TeamResponse(team.getId(), team.getLeader().getId(), team.getName(), team.getContact(),
                team.getBaseLatitude(), team.getBaseLongitude(), team.getVerification(),
                team.getAvailability(), team.getVersion());
    }
}
