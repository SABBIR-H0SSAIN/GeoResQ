package com.example.georesq.announcement;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.georesq.common.security.UserPrincipal;

@RestController
@RequestMapping("/api/v1")
class AnnouncementController {
    private final AnnouncementService announcements;

    AnnouncementController(AnnouncementService announcements) {
        this.announcements = announcements;
    }

    @GetMapping("/public/announcements")
    List<AnnouncementResponse> listPublished() {
        return announcements.listPublished();
    }

    @GetMapping("/announcements")
    List<AnnouncementResponse> listAll() {
        return announcements.listAll();
    }

    @PostMapping("/announcements")
    @ResponseStatus(HttpStatus.CREATED)
    AnnouncementResponse create(@Valid @RequestBody AnnouncementRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return announcements.create(principal, request);
    }

    @PutMapping("/announcements/{id}")
    AnnouncementResponse update(@PathVariable long id, @Valid @RequestBody AnnouncementRequest request) {
        return announcements.update(id, request);
    }

    @DeleteMapping("/announcements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        announcements.delete(id);
    }
}
