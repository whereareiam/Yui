package me.whereareiam.yui.api.journey.session.model;

import lombok.Value;
import lombok.With;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;

/**
 * Where a member's journey stands, which Yui keeps in its database while the journey runs: the step it waits on, when
 * it began and when the member last answered. It is all Yui keeps of a journey over a restart; the journey's own state
 * is rebuilt from it by the plugin that owns the journey ({@code JourneyConfigurationDefinition#resume}).
 */
@Value
@With
public class JourneyPosition {
	/**
	 * The journey, such as {@code onboarding}.
	 */
	@NotNull String journeyId;

	/**
	 * The member it is for, by user id.
	 */
	long participantId;

	/**
	 * The step it stands on.
	 */
	@NotNull String stepId;

	/**
	 * When the journey began; a resumed journey keeps the time it first began.
	 */
	@NotNull Instant startedAt;

	/**
	 * When the member last answered, or {@link #startedAt} before they did; what reminders and deadlines count from.
	 */
	@NotNull Instant answeredAt;
}
