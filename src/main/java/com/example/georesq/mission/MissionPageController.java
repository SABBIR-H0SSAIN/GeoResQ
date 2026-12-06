package com.example.georesq.mission;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.mission.dto.AssignMissionDto;
import com.example.georesq.mission.dto.EligibleTeamCandidateDto;
import com.example.georesq.mission.dto.MissionResponse;
import com.example.georesq.mission.dto.UpdateMissionStatusDto;
import com.example.georesq.request.EmergencyRequestService;
import com.example.georesq.request.dto.EmergencyRequestResponse;

@Controller
@RequestMapping("/missions")
public class MissionPageController {

	private final MissionService missionService;
	private final EmergencyRequestService requestService;

	public MissionPageController(
			MissionService missionService,
			EmergencyRequestService requestService
	) {
		this.missionService = missionService;
		this.requestService = requestService;
	}

	@GetMapping
	public String listPage(@AuthenticationPrincipal UserPrincipal actor, Model model) {
		model.addAttribute("missions", missionService.listMissionsForActor(actor));
		return "missions/list";
	}

	@GetMapping("/{id}")
	public String detailPage(
			@PathVariable Long id,
			@AuthenticationPrincipal UserPrincipal actor,
			Model model
	) {
		MissionResponse mission = missionService.getMission(id, actor);
		model.addAttribute("mission", mission);
		return "missions/detail";
	}

	@PostMapping("/{id}/status")
	public String transitionFromPage(
			@PathVariable Long id,
			@RequestParam MissionStatus status,
			@RequestParam(required = false) String notes,
			@AuthenticationPrincipal UserPrincipal actor,
			RedirectAttributes redirectAttributes
	) {
		missionService.updateStatus(id, new UpdateMissionStatusDto(status, notes), actor);
		redirectAttributes.addFlashAttribute("successMessage", "Mission status updated to " + status + ".");
		return "redirect:/missions/" + id;
	}

	@GetMapping("/admin/queue")
	public String adminQueuePage(
			@RequestParam(required = false) Long requestId,
			@AuthenticationPrincipal UserPrincipal actor,
			Model model
	) {
		List<EmergencyRequestResponse> pendingRequests = requestService.listPendingQueue(actor);
		model.addAttribute("pendingRequests", pendingRequests);
		Long selectedRequestId = requestId;
		if (selectedRequestId == null && !pendingRequests.isEmpty()) {
			selectedRequestId = pendingRequests.get(0).id();
		} else if (requestId != null && pendingRequests.stream().noneMatch(request -> request.id().equals(requestId))) {
			model.addAttribute("feedback", "That request is no longer in the pending queue. Select another request.");
			selectedRequestId = null;
		}
		model.addAttribute("selectedRequestId", selectedRequestId);
		List<EligibleTeamCandidateDto> candidates = selectedRequestId != null
				? missionService.rankEligibleTeamsForRequest(selectedRequestId, actor)
				: List.of();
		model.addAttribute("eligibleTeams", candidates);
		return "missions/assign";
	}

	@PostMapping("/admin/assign")
	public String assignFromQueue(
			@RequestParam Long requestId,
			@RequestParam Long teamId,
			@RequestParam(required = false) String notes,
			@AuthenticationPrincipal UserPrincipal actor,
			RedirectAttributes redirectAttributes
	) {
		MissionResponse mission = missionService.assignMission(new AssignMissionDto(requestId, teamId, notes), actor);
		redirectAttributes.addFlashAttribute("successMessage", "Assigned mission #" + mission.id() + ".");
		return "redirect:/missions/" + mission.id();
	}
}
