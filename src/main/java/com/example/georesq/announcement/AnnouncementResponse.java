package com.example.georesq.announcement;

import java.time.Instant;

public record AnnouncementResponse(
        long id,
        long creatorId,
        String title,
        String body,
        AnnouncementPriority priority,
        boolean published,
        Instant createdAt,
        Instant updatedAt) {
    public static AnnouncementResponse from(Announcement announcement) {
        return new AnnouncementResponse(
                announcement.getId(),
                announcement.getCreator().getId(),
                announcement.getTitle(),
                announcement.getBody(),
                announcement.getPriority(),
                announcement.isPublished(),
                announcement.getCreatedAt(),
                announcement.getUpdatedAt());
    }
}
