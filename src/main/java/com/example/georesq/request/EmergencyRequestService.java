package com.example.georesq.request;

import java.util.EnumSet;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.georesq.common.exception.ConflictException;
import com.example.georesq.common.exception.ForbiddenActionException;
import com.example.georesq.common.exception.ResourceNotFoundException;
import com.example.georesq.common.security.UserPrincipal;
import com.example.georesq.request.dto.CreateEmergencyRequestDto;
import com.example.georesq.request.dto.EmergencyMapMarkerResponse;
import com.example.georesq.request.dto.EmergencyRequestResponse;
import com.example.georesq.request.dto.UpdateEmergencyRequestDto;
import com.example.georesq.user.RoleName;
import com.example.georesq.user.UserAccount;
import com.example.georesq.user.UserAccountRepository;

@Service
public class EmergencyRequestService {

	private final EmergencyRequestRepository requestRepository;
	private final UserAccountRepository accountRepository;

	public EmergencyRequestService(
			EmergencyRequestRepository requestRepository,
			UserAccountRepository accountRepository
	) {
		this.requestRepository = requestRepository;
		this.accountRepository = accountRepository;
	}

	@Transactional
	public EmergencyRequestResponse create(CreateEmergencyRequestDto dto, UserPrincipal actor) {
		if (!actor.hasRole(RoleName.CITIZEN)) {
			throw new ForbiddenActionException("Only citizens can submit emergency requests.");
		}
		UserAccount citizen = accountRepository.findById(actor.accountId())
				.orElseThrow(() -> new ResourceNotFoundException("Citizen account not found."));
		EmergencyRequest entity = new EmergencyRequest(
				citizen,
				dto.alertId(),
				dto.category(),
				dto.description().trim(),
				dto.peopleCount(),
				dto.latitude(),
				dto.longitude()
		);
		return EmergencyRequestResponse.from(requestRepository.save(entity));
	}

	@Transactional(readOnly = true)
	public List<EmergencyRequestResponse> listForActor(UserPrincipal actor) {
		List<EmergencyRequest> results = actor.hasRole(RoleName.ADMIN)
				? requestRepository.findAllByOrderByCreatedAtDesc()
				: requestRepository.findByCitizenIdOrderByCreatedAtDesc(actor.accountId());
		return results.stream().map(EmergencyRequestResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public EmergencyRequestResponse getById(Long id, UserPrincipal actor) {
		EmergencyRequest request = findRequestOrThrow(id);
		assertCanRead(request, actor);
		return EmergencyRequestResponse.from(request);
	}

	@Transactional
	public EmergencyRequestResponse update(Long id, UpdateEmergencyRequestDto dto, UserPrincipal actor) {
		EmergencyRequest request = findRequestOrThrow(id);
		assertCanMutatePending(request, actor);
		request.setAlertId(dto.alertId());
		request.setCategory(dto.category());
		request.setDescription(dto.description().trim());
		request.setPeopleCount(dto.peopleCount());
		request.setLatitude(dto.latitude());
		request.setLongitude(dto.longitude());
		return EmergencyRequestResponse.from(requestRepository.save(request));
	}

	@Transactional
	public EmergencyRequestResponse cancel(Long id, UserPrincipal actor) {
		EmergencyRequest request = findRequestOrThrow(id);
		assertCanMutatePending(request, actor);
		request.setStatus(EmergencyRequestStatus.CANCELLED);
		return EmergencyRequestResponse.from(requestRepository.save(request));
	}

	@Transactional(readOnly = true)
	public List<EmergencyRequestResponse> listPendingQueue(UserPrincipal actor) {
		if (!actor.hasRole(RoleName.ADMIN)) {
			throw new ForbiddenActionException("Admin role is required to view the pending dispatch queue.");
		}
		return requestRepository.findByStatusOrderByCreatedAtAsc(EmergencyRequestStatus.PENDING)
				.stream()
				.map(EmergencyRequestResponse::from)
				.toList();
	}

    @Transactional(readOnly = true)
    public List<PublicIncidentArea> listPublicIncidentAreas() {
        return requestRepository.findByStatusInOrderByCreatedAtDesc(
                        EnumSet.of(EmergencyRequestStatus.PENDING, EmergencyRequestStatus.ASSIGNED,
                                EmergencyRequestStatus.IN_PROGRESS))
                .stream()
                .map(request -> new PublicIncidentArea(
                        cellCenter(request.getLatitude(), 90), cellCenter(request.getLongitude(), 180)))
                .distinct()
                .toList();
    }

    private static double cellCenter(double coordinate, double limit) {
        // A quarter-degree cell identifies an area, never an individual request.
        return Math.min(limit - 0.125, Math.floor(coordinate * 4) / 4 + 0.125);
    }

    public record PublicIncidentArea(double latitude, double longitude) {
    }

	@Transactional(readOnly = true)
	public List<EmergencyMapMarkerResponse> listAdminExactMapMarkers(UserPrincipal actor) {
		if (!actor.hasRole(RoleName.ADMIN)) {
			throw new ForbiddenActionException("Exact emergency coordinates are restricted to administrators.");
		}
		var activeStatuses = EnumSet.of(
				EmergencyRequestStatus.PENDING,
				EmergencyRequestStatus.ASSIGNED,
				EmergencyRequestStatus.IN_PROGRESS
		);
		return requestRepository.findByStatusInOrderByCreatedAtDesc(activeStatuses)
				.stream()
				.map(req -> EmergencyMapMarkerResponse.fromRequest(req, null))
				.toList();
	}

	EmergencyRequest findRequestOrThrow(Long id) {
		return requestRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Emergency request not found: " + id));
	}

	void assertCanRead(EmergencyRequest request, UserPrincipal actor) {
		if (actor.hasRole(RoleName.ADMIN)) {
			return;
		}
		if (!request.isOwnedBy(actor.accountId())) {
			throw new ForbiddenActionException("You can only view your own emergency requests.");
		}
	}

	void assertCanMutatePending(EmergencyRequest request, UserPrincipal actor) {
		if (!actor.hasRole(RoleName.ADMIN) && !request.isOwnedBy(actor.accountId())) {
			throw new ForbiddenActionException("You can only modify your own emergency requests.");
		}
		if (request.getStatus() != EmergencyRequestStatus.PENDING) {
			throw new ConflictException("Only pending emergency requests can be edited or cancelled.");
		}
	}
}
