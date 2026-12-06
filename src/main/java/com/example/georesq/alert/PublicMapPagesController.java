package com.example.georesq.alert;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

import com.example.georesq.announcement.AnnouncementService;
import com.example.georesq.request.EmergencyRequestService;

import jakarta.servlet.http.HttpServletResponse;

@Controller
class PublicMapPagesController {
    private final DisasterAlertService alerts;
    private final AnnouncementService announcements;

    private final EmergencyRequestService requests;

    PublicMapPagesController(DisasterAlertService alerts, AnnouncementService announcements,
            EmergencyRequestService requests) {
        this.alerts = alerts;
        this.announcements = announcements;
        this.requests = requests;
    }

    @GetMapping("/")
    String home(Model model) {
        model.addAttribute("alerts", alerts.listActivePublicAlerts());
        model.addAttribute("announcements", announcements.listPublished());
        model.addAttribute("incidentAreas", requests.listPublicIncidentAreas());
        return "map/index";
    }

    @GetMapping("/alerts")
    String alertsPage(Model model) {
        model.addAttribute("alerts", alerts.listActivePublicAlerts());
        return "alerts/list";
    }

    @GetMapping("/alerts/{id}")
    String alertDetail(@PathVariable long id, Model model, HttpServletResponse response) {
        try {
            model.addAttribute("alert", alerts.getActivePublicAlert(id));
            return "alerts/detail";
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() != HttpStatus.NOT_FOUND) {
                throw exception;
            }
            response.setStatus(HttpStatus.NOT_FOUND.value());
            return "error/404";
        }
    }

    @GetMapping("/announcements")
    String announcementsPage(Model model) {
        model.addAttribute("announcements", announcements.listPublished());
        return "announcements/list";
    }
}
