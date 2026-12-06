package com.example.georesq.announcement;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AnnouncementRequest(
        @NotBlank(message = "Enter an announcement title.")
        @Size(max = 160)
        String title,
        @NotBlank(message = "Enter public safety instructions.")
        @Size(max = 2000)
        String body,
        @NotNull(message = "Select a priority.")
        AnnouncementPriority priority,
        boolean published) {
}
