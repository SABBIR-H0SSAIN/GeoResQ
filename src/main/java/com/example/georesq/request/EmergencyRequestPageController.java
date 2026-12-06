package com.example.georesq.request;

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
import com.example.georesq.mission.MissionService;
import com.example.georesq.request.dto.CreateEmergencyRequestDto;
import com.example.georesq.request.dto.EmergencyRequestResponse;
import com.example.georesq.request.dto.UpdateEmergencyRequestDto;
import com.example.georesq.user.RoleName;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/requests")
public class EmergencyRequestPageController {

	private final EmergencyRequestService requestService;
	private final MissionService missionService;

	public EmergencyRequestPageController(EmergencyRequestService requestService, MissionService missionService) {
		this.requestService = requestService;
		this.missionService = missionService;
	}

	@GetMapping
	public String listPage(@AuthenticationPrincipal UserPrincipal actor, Model model) {
		model.addAttribute("requests", requestService.listForActor(actor));
		return "requests/list";
	}

	@GetMapping("/new")
	public String createForm(Model model) {
		if (!model.containsAttribute("requestForm")) {
			model.addAttribute("requestForm", new CreateEmergencyRequestDto(
					null, EmergencyCategory.FLOOD_RESCUE, "", 1, null, null));
		}
		model.addAttribute("categories", EmergencyCategory.values());
		return "requests/form";
	}

	@PostMapping
	public String submitForm(
			@Valid @ModelAttribute("requestForm") CreateEmergencyRequestDto dto,
			BindingResult bindingResult,
			@AuthenticationPrincipal UserPrincipal actor,
			Model model,
			RedirectAttributes redirectAttributes
	) {
		if (bindingResult.hasErrors()) {
			model.addAttribute("categories", EmergencyCategory.values());
			return "requests/form";
		}
		EmergencyRequestResponse created = requestService.create(dto, actor);
		redirectAttributes.addFlashAttribute("successMessage", "Emergency request #" + created.id() + " submitted.");
		return "redirect:/requests/" + created.id();
	}

	@GetMapping("/{id}")
	public String detailPage(
			@PathVariable Long id,
			@AuthenticationPrincipal UserPrincipal actor,
			Model model
	) {
		EmergencyRequestResponse item = populateDetail(id, actor, model);
		model.addAttribute("updateForm", new UpdateEmergencyRequestDto(
				item.alertId(),
				item.category(),
				item.description(),
				item.peopleCount(),
				item.latitude(),
				item.longitude()
		));
		return "requests/detail";
	}

	@PostMapping("/{id}/edit")
	public String updateFromPage(
			@PathVariable Long id,
			@Valid @ModelAttribute("updateForm") UpdateEmergencyRequestDto dto,
			BindingResult bindingResult,
			@AuthenticationPrincipal UserPrincipal actor,
			Model model,
			RedirectAttributes redirectAttributes
	) {
		if (bindingResult.hasErrors()) {
			populateDetail(id, actor, model);
			return "requests/detail";
		}
		requestService.update(id, dto, actor);
		redirectAttributes.addFlashAttribute("successMessage", "Emergency request updated.");
		return "redirect:/requests/" + id;
	}

	@PostMapping("/{id}/cancel")
	public String cancelFromPage(
			@PathVariable Long id,
			@AuthenticationPrincipal UserPrincipal actor,
			RedirectAttributes redirectAttributes
	) {
		requestService.cancel(id, actor);
		redirectAttributes.addFlashAttribute("successMessage", "Emergency request cancelled.");
		return "redirect:/requests/" + id;
	}

	private EmergencyRequestResponse populateDetail(Long id, UserPrincipal actor, Model model) {
		EmergencyRequestResponse request = requestService.getById(id, actor);
		model.addAttribute("requestItem", request);
		model.addAttribute("categories", EmergencyCategory.values());
		model.addAttribute("canDispatch", actor.hasRole(RoleName.ADMIN)
				&& request.status() == EmergencyRequestStatus.PENDING);
		missionService.latestMissionIdForRequest(id, actor)
				.ifPresent(missionId -> model.addAttribute("missionId", missionId));
		return request;
	}
}
