package com.example.georesq.mission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.example.georesq.common.exception.InvalidStateTransitionException;

class MissionStateTest {

	@Test
	void allowsValidForwardAndCancellationTransitions() {
		assertThat(MissionState.fromStatus(MissionStatus.ASSIGNED).transitionTo(MissionStatus.ACCEPTED))
				.isEqualTo(MissionStatus.ACCEPTED);
		assertThat(MissionState.fromStatus(MissionStatus.ASSIGNED).transitionTo(MissionStatus.DECLINED))
				.isEqualTo(MissionStatus.DECLINED);
		assertThat(MissionState.fromStatus(MissionStatus.ACCEPTED).transitionTo(MissionStatus.ON_THE_WAY))
				.isEqualTo(MissionStatus.ON_THE_WAY);
		assertThat(MissionState.fromStatus(MissionStatus.ON_THE_WAY).transitionTo(MissionStatus.ARRIVED))
				.isEqualTo(MissionStatus.ARRIVED);
		assertThat(MissionState.fromStatus(MissionStatus.ARRIVED).transitionTo(MissionStatus.COMPLETED))
				.isEqualTo(MissionStatus.COMPLETED);
	}

	@Test
	void rejectsIllegalAndTerminalTransitions() {
		assertThatThrownBy(() -> MissionState.fromStatus(MissionStatus.ASSIGNED).transitionTo(MissionStatus.COMPLETED))
				.isInstanceOf(InvalidStateTransitionException.class);
		assertThatThrownBy(() -> MissionState.fromStatus(MissionStatus.COMPLETED).transitionTo(MissionStatus.ACCEPTED))
				.isInstanceOf(InvalidStateTransitionException.class);
		assertThatThrownBy(() -> MissionState.fromStatus(MissionStatus.DECLINED).transitionTo(MissionStatus.ON_THE_WAY))
				.isInstanceOf(InvalidStateTransitionException.class);
		assertThatThrownBy(() -> MissionState.fromStatus(MissionStatus.CANCELLED).transitionTo(MissionStatus.ARRIVED))
				.isInstanceOf(InvalidStateTransitionException.class);
	}
}
