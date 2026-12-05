package com.example.georesq.mission;

public enum MissionStatus {
	ASSIGNED,
	ACCEPTED,
	ON_THE_WAY,
	ARRIVED,
	COMPLETED,
	DECLINED,
	CANCELLED;

	public boolean isTerminal() {
		return this == COMPLETED || this == DECLINED || this == CANCELLED;
	}
}
