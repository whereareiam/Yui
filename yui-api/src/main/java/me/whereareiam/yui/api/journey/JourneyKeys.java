package me.whereareiam.yui.api.journey;

import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Key;
import org.jetbrains.annotations.NotNull;

/**
 * Shared typed keys for journey-related metadata.
 */
public final class JourneyKeys {
	/**
	 * Timeout seconds attribute key for journey session metadata.
	 */
	public static final @NotNull Key<Long> TIMEOUT_SECONDS = Key.of("journey.timeout.seconds", Long.class);

	/**
	 * Session id attribute key for journey-bound components.
	 */
	public static final @NotNull Key<String> SESSION_ID = Key.of("journey.session.id", String.class);

	/**
	 * Creates the attributes of a session's components: they carry the session's id and only its participant may use
	 * them, so someone else reads Yui's refusal instead of moving the journey on.
	 *
	 * @param sessionId     journey session id
	 * @param participantId the id of the session's participant
	 * @return component attributes with session id, for the participant alone
	 */
	public static @NotNull ComponentAttributes forSession(@NotNull String sessionId, long participantId) {
		return ComponentAttributes.builder()
				.put(SESSION_ID, sessionId)
				.onlyFor(participantId)
				.build();
	}
}
