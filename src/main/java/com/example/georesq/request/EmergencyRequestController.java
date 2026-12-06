package com.example.georesq.request;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.request.dto.CreateEmergencyRequestDto;
import com.example.georesq.request.dto.EmergencyMapMarkerResponse;
import com.example.georesq.request.dto.EmergencyRequestResponse;
import com.example.georesq.request.dto.UpdateEmergencyRequestDto;

import jakarta.validation.Valid;

@RestController
public class EmergencyRequestController {

	private final EmergencyRequestService requestService;

	public EmergencyRequestController(EmergencyRequestService requestService) {
		this.requestService = requestService;
	}

	@PostMapping("/api/v1/requests")
	public ResponseEntity<EmergencyRequestResponse> create(
			@Valid @RequestBody CreateEmergencyRequestDto dto,
			@AuthenticationPrincipal UserPrincipal actor
	) {
		EmergencyRequestResponse created = requestService.create(dto, actor);
		return ResponseEntity.created(URI.create("/api/v1/requests/" + created.id())).body(created);
	}

	@GetMapping("/api/v1/requests")
	public List<EmergencyRequestResponse> list(@AuthenticationPrincipal UserPrincipal actor) {
		return requestService.listForActor(actor);
	}

	@GetMapping("/api/v1/requests/{id}")
	public EmergencyRequestResponse getOne(
			@PathVariable Long id,
			@AuthenticationPrincipal UserPrincipal actor
	) {
		return requestService.getById(id, actor);
	}

	@PutMapping("/api/v1/requests/{id}")
	public EmergencyRequestResponse update(
			@PathVariable Long id,
			@Valid @RequestBody UpdateEmergencyRequestDto dto,
			@AuthenticationPrincipal UserPrincipal actor
	) {
		return requestService.update(id, dto, actor);
	}

	@PostMapping("/api/v1/requests/{id}/cancel")
	public EmergencyRequestResponse cancel(
			@PathVariable Long id,
			@AuthenticationPrincipal UserPrincipal actor
	) {
		return requestService.cancel(id, actor);
	}

	@GetMapping("/api/v1/admin/map/emergency-requests")
	public List<EmergencyMapMarkerResponse> adminMapMarkers(@AuthenticationPrincipal UserPrincipal actor) {
		return requestService.listAdminExactMapMarkers(actor);
	}
}
