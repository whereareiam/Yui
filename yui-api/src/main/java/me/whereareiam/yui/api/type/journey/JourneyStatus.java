package me.whereareiam.yui.api.type.journey;

/**
 * Where a journey's session stands: running a step, waiting for the member, or ended as completed, cancelled or
 * failed. Sessions are searched by it, such as the open ones of a member.
 */
public enum JourneyStatus {
	RUNNING,
	WAITING,
	COMPLETED,
	CANCELLED,
	FAILED
}
