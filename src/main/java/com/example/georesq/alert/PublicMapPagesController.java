package com.example.georesq.alert;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.example.georesq.announcement.AnnouncementService;

@Controller
class PublicMapPagesController {
    private final DisasterAlertService alerts;
    private final AnnouncementService announcements;

    PublicMapPagesController(DisasterAlertService alerts, AnnouncementService announcements) {
        this.alerts = alerts;
        this.announcements = announcements;
    }

    @GetMapping("/")
    String home(Model model) {
        model.addAttribute("alerts", alerts.listActivePublicAlerts());
        model.addAttribute("announcements", announcements.listPublished());
        return "map/index";
    }

    @GetMapping("/alerts")
    String alertsPage(Model model) {
        model.addAttribute("alerts", alerts.listActivePublicAlerts());
        return "alerts/list";
    }

    @GetMapping("/announcements")
    String announcementsPage(Model model) {
        model.addAttribute("announcements", announcements.listPublished());
        return "announcements/list";
    }
}
