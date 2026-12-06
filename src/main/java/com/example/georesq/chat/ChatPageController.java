package com.example.georesq.chat;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.mission.MissionService;

@Controller
@RequestMapping("/missions/{missionId}/chat")
public class ChatPageController {

	private final MissionService missionService;
	private final ChatService chatService;

	public ChatPageController(MissionService missionService, ChatService chatService) {
		this.missionService = missionService;
		this.chatService = chatService;
	}

	@GetMapping
	public String chatPanel(
			@PathVariable Long missionId,
			@AuthenticationPrincipal UserPrincipal actor,
			Model model
	) {
		model.addAttribute("mission", missionService.getMission(missionId, actor));
		model.addAttribute("messages", chatService.getMissionHistory(missionId, actor));
		return "chat/panel";
	}
}
