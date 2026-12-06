package com.example.georesq.dashboard;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class AdminDashboardPageController {
    private final DashboardService dashboard;

    AdminDashboardPageController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/admin/dashboard")
    String dashboardPage(Model model) {
        model.addAttribute("summary", dashboard.summary());
        return "admin/dashboard";
    }
}
