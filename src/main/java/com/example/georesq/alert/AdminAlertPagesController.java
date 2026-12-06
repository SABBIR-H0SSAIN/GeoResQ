package com.example.georesq.alert;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.georesq.common.security.UserPrincipal;

@Controller
@RequestMapping("/admin/alerts")
class AdminAlertPagesController {
    private static final String EDITOR = "admin/alert-editor";
    private static final String LIST_REDIRECT = "redirect:/admin/alerts";
    private final DisasterAlertService service;

    AdminAlertPagesController(DisasterAlertService service) {
        this.service = service;
    }

    @GetMapping
    String list(Model model) {
        model.addAttribute("items", service.listAll());
        return "admin/alert-list";
    }

    @GetMapping("/new")
    String newForm(Model model) {
        model.addAttribute("draft", new AlertRequest("", null, null, "", null, null, null, null, 0.0));
        return editor(model);
    }

    @GetMapping("/{id}/edit")
    String editForm(@PathVariable long id, Model model) {
        var item = service.detail(id);
        model.addAttribute("itemId", id);
        model.addAttribute("editVersion", item.version());
        model.addAttribute("draft", new AlertRequest(
                item.title(), item.disasterType(), item.severity(), item.description(), item.zoneType(), item.centerLatitude(), item.centerLongitude(), item.radiusMeters(), item.warningBufferMeters()));
        return editor(model);
    }

    @PostMapping
    String create(@Valid @ModelAttribute("draft") AlertRequest draft, BindingResult validation,
            @AuthenticationPrincipal UserPrincipal principal, Model model,
            HttpServletResponse response, RedirectAttributes flash) {
        if (validation.hasErrors()) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            return editor(model);
        }
        service.create(principal, draft);
        flash.addFlashAttribute("success", "Alert created.");
        return LIST_REDIRECT;
    }

    @PostMapping("/{id}/edit")
    String update(@PathVariable long id, @RequestParam long version,
            @Valid @ModelAttribute("draft") AlertRequest draft, BindingResult validation, Model model,
            HttpServletResponse response, RedirectAttributes flash) {
        model.addAttribute("itemId", id);
        model.addAttribute("editVersion", version);
        if (validation.hasErrors()) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            return editor(model);
        }
        try {
            service.update(id, draft, version);
        } catch (ResponseStatusException exception) {
            if (!exception.getStatusCode().equals(HttpStatus.CONFLICT)) throw exception;
            response.setStatus(HttpStatus.CONFLICT.value());
            model.addAttribute("feedback", exception.getReason());
            return editor(model);
        }
        flash.addFlashAttribute("success", "Alert updated.");
        return LIST_REDIRECT;
    }

    @PostMapping("/{id}/delete")
    String delete(@PathVariable long id, RedirectAttributes flash) {
        service.delete(id);
        flash.addFlashAttribute("success", "Alert deleted.");
        return LIST_REDIRECT;
    }

    @PostMapping("/{id}/publish")
    String publish(@PathVariable long id, @RequestParam long version, RedirectAttributes flash) {
        return changeStatus(() -> service.publish(id, version), "Alert published.", flash);
    }

    @PostMapping("/{id}/resolve")
    String resolve(@PathVariable long id, @RequestParam long version, RedirectAttributes flash) {
        return changeStatus(() -> service.resolve(id, version), "Alert resolved.", flash);
    }

    private String changeStatus(Runnable action, String message, RedirectAttributes flash) {
        try {
            action.run();
            flash.addFlashAttribute("success", message);
        } catch (ResponseStatusException exception) {
            if (!exception.getStatusCode().equals(HttpStatus.CONFLICT)) throw exception;
            flash.addFlashAttribute("feedback", exception.getReason());
        }
        return LIST_REDIRECT;
    }

    private String editor(Model model) {
        model.addAttribute("disasterTypeOptions", DisasterType.values());
        model.addAttribute("severityOptions", AlertSeverity.values());
        model.addAttribute("zoneTypeOptions", ZoneType.values());
        return EDITOR;
    }
}
