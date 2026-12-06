package com.example.georesq.mission;

import java.util.EnumSet;
import java.util.Set;

import com.example.georesq.common.exception.InvalidStateTransitionException;

public enum MissionState {
	ASSIGNED(EnumSet.of(MissionStatus.ACCEPTED, MissionStatus.DECLINED)),
	ACCEPTED(EnumSet.of(MissionStatus.ON_THE_WAY, MissionStatus.CANCELLED)),
	ON_THE_WAY(EnumSet.of(MissionStatus.ARRIVED, MissionStatus.CANCELLED)),
	ARRIVED(EnumSet.of(MissionStatus.COMPLETED)),
	COMPLETED(EnumSet.noneOf(MissionStatus.class)),
	DECLINED(EnumSet.noneOf(MissionStatus.class)),
	CANCELLED(EnumSet.noneOf(MissionStatus.class));

	private final Set<MissionStatus> allowedNextStatuses;

	MissionState(Set<MissionStatus> allowedNextStatuses) {
		this.allowedNextStatuses = allowedNextStatuses;
	}

	public static MissionState fromStatus(MissionStatus status) {
		if (status == null) {
			throw new InvalidStateTransitionException("Mission status cannot be null.");
		}
		return MissionState.valueOf(status.name());
	}

	public boolean canTransitionTo(MissionStatus target) {
		return target != null && allowedNextStatuses.contains(target);
	}

	public Set<MissionStatus> getAllowedNextStatuses() {
		return EnumSet.copyOf(allowedNextStatuses);
	}

	public MissionStatus transitionTo(MissionStatus target) {
		if (!canTransitionTo(target)) {
			throw new InvalidStateTransitionException(
					"Cannot transition mission from " + this.name() + " to " + target + "."
			);
		}
		return target;
	}
}
