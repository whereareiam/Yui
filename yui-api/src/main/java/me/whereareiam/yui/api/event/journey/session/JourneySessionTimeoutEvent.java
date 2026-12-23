package me.whereareiam.yui.api.event.journey.session;

import lombok.Getter;
import me.whereareiam.yui.api.event.journey.JourneyEvent;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

/**
 * A journey was cancelled because its member did not answer within its {@code JourneyKeys.TIMEOUT_SECONDS}.
 */
@Getter
public final class JourneySessionTimeoutEvent extends JourneyEvent {
	private final long timeoutSeconds;
	private final @NotNull Duration elapsed;

	/**
	 * Creates a timeout event.
	 *
	 * @param session timed out session
	 * @param timeoutSeconds effective timeout in seconds
	 * @param elapsed elapsed runtime duration
	 */
	public JourneySessionTimeoutEvent(
			@NotNull JourneySession<?> session,
			long timeoutSeconds,
			@NotNull Duration elapsed
	) {
		super(session);
		this.timeoutSeconds = timeoutSeconds;
		this.elapsed = elapsed;
	}
}
