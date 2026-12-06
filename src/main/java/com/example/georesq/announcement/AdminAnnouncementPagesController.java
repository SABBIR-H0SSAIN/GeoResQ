package com.example.georesq.announcement;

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

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.georesq.common.security.UserPrincipal;

@Controller
@RequestMapping("/admin/announcements")
class AdminAnnouncementPagesController {
    private static final String EDITOR = "admin/announcement-editor";
    private static final String LIST_REDIRECT = "redirect:/admin/announcements";
    private final AnnouncementService service;

    AdminAnnouncementPagesController(AnnouncementService service) {
        this.service = service;
    }

    @GetMapping
    String list(Model model) {
        model.addAttribute("items", service.listAll());
        return "admin/announcement-list";
    }

    @GetMapping("/new")
    String newForm(Model model) {
        model.addAttribute("draft", new AnnouncementRequest("", "", AnnouncementPriority.NORMAL, false));
        return editor(model);
    }

    @GetMapping("/{id}/edit")
    String editForm(@PathVariable long id, Model model) {
        var item = service.detail(id);
        model.addAttribute("itemId", id);

        model.addAttribute("draft", new AnnouncementRequest(
                item.title(), item.body(), item.priority(), item.published()));
        return editor(model);
    }

    @PostMapping
    String create(@Valid @ModelAttribute("draft") AnnouncementRequest draft, BindingResult validation,
            @AuthenticationPrincipal UserPrincipal principal, Model model,
            HttpServletResponse response, RedirectAttributes flash) {
        if (validation.hasErrors()) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            return editor(model);
        }
        service.create(principal, draft);
        flash.addFlashAttribute("success", "Announcement created.");
        return LIST_REDIRECT;
    }

    @PostMapping("/{id}/edit")
    String update(@PathVariable long id,
            @Valid @ModelAttribute("draft") AnnouncementRequest draft, BindingResult validation, Model model,
            HttpServletResponse response, RedirectAttributes flash) {
        model.addAttribute("itemId", id);

        if (validation.hasErrors()) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            return editor(model);
        }
        service.update(id, draft);
        flash.addFlashAttribute("success", "Announcement updated.");
        return LIST_REDIRECT;
    }

    @PostMapping("/{id}/delete")
    String delete(@PathVariable long id, RedirectAttributes flash) {
        service.delete(id);
        flash.addFlashAttribute("success", "Announcement deleted.");
        return LIST_REDIRECT;
    }

    private String editor(Model model) {
        model.addAttribute("priorityOptions", AnnouncementPriority.values());
        return EDITOR;
    }
}
