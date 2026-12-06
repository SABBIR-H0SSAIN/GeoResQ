package com.example.georesq.announcement;

import java.time.Clock;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.user.UserAccountRepository;

@Service
@Transactional(readOnly = true)
public class AnnouncementService {
    private final AnnouncementRepository announcements;
    private final UserAccountRepository accounts;
    private final Clock clock;

    @Autowired
    public AnnouncementService(AnnouncementRepository announcements, UserAccountRepository accounts) {
        this(announcements, accounts, Clock.systemUTC());
    }

    AnnouncementService(AnnouncementRepository announcements, UserAccountRepository accounts, Clock clock) {
        this.announcements = announcements;
        this.accounts = accounts;
        this.clock = clock;
    }

    public List<AnnouncementResponse> listPublished() {
        return announcements.findByPublishedTrueOrderByCreatedAtDescIdDesc()
                .stream()
                .map(AnnouncementResponse::from)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<AnnouncementResponse> listAll() {
        return announcements.findAll(Sort.by(Sort.Direction.DESC, "createdAt", "id"))
                .stream()
                .map(AnnouncementResponse::from)
                .toList();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AnnouncementResponse create(UserPrincipal principal, AnnouncementRequest request) {
        Announcement announcement = new Announcement(
                accounts.getReferenceById(principal.accountId()),
                request,
                clock.instant());
        return AnnouncementResponse.from(announcements.saveAndFlush(announcement));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AnnouncementResponse update(long id, AnnouncementRequest request) {
        Announcement announcement = find(id);
        announcement.update(request, clock.instant());
        announcements.flush();
        return AnnouncementResponse.from(announcement);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(long id) {
        Announcement announcement = find(id);
        announcements.delete(announcement);
        announcements.flush();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public AnnouncementResponse detail(long id) {
        return AnnouncementResponse.from(find(id));
    }

    private Announcement find(long id) {
        return announcements.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Announcement not found."));
    }
}
