package me.whereareiam.yui.common.journey;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.DeadlineAction;
import me.whereareiam.yui.api.deadline.Deadlines;
import me.whereareiam.yui.api.event.journey.JourneyCancelledEvent;
import me.whereareiam.yui.api.event.journey.JourneyCompletedEvent;
import me.whereareiam.yui.api.event.journey.JourneyFailedEvent;
import me.whereareiam.yui.api.event.journey.session.JourneySessionRemovedEvent;
import me.whereareiam.yui.api.event.journey.session.JourneySessionStartedEvent;
import me.whereareiam.yui.api.event.journey.session.JourneySessionTimeoutEvent;
import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.journey.definition.model.JourneyDefinition;
import me.whereareiam.yui.api.journey.session.JourneySessionService;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import me.whereareiam.yui.api.journey.type.JourneyStatus;
import me.whereareiam.yui.common.journey.engine.JourneyEngine;
import me.whereareiam.yui.common.journey.position.JourneyPositions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Cancels a journey whose member did not answer for its {@link JourneyKeys#TIMEOUT_SECONDS}: a stored deadline,
 * counted from the member's last answer as the journey's position keeps it, so a restart does not reset it. It is set
 * when the session starts, resumed ones included, moved on every answer, and called off when the session ends any
 * other way; a session it cancelled is published as timed out.
 */
@Component
@RequiredArgsConstructor
public class JourneyTimeouts implements DeadlineAction {
	/**
	 * The action of a journey's timeout, whose subject is the session's id.
	 */
	static final String TIMEOUT = "journey.timeout";

	private final @NotNull JourneySessionService sessionService;
	private final @NotNull JourneyDefinitionRegistry definitionRegistry;
	private final @NotNull JourneyEngine engine;
	private final @NotNull JourneyPositions positions;
	private final @NotNull Deadlines deadlines;
	private final @NotNull ApplicationEventPublisher eventPublisher;
	private final @NotNull Clock clock;

	@Override
	public @NotNull String getId() {
		return TIMEOUT;
	}

	@EventListener
	public void onSessionStarted(@NotNull JourneySessionStartedEvent event) {
		JourneySession<?> session = event.getSession();
		Instant answered = positions.answeredAt(session.getJourneyId(), session.getParticipantId()).orElseGet(clock::instant);
		count(session, answered);
	}

	/**
	 * The member answered: the timeout counts from now.
	 *
	 * @param session the member's session
	 */
	public void answered(@NotNull JourneySession<?> session) {
		count(session, clock.instant());
	}

	@EventListener
	public void onSessionCompleted(@NotNull JourneyCompletedEvent event) {
		deadlines.cancel(key(event.getSession()));
	}

	@EventListener
	public void onSessionCancelled(@NotNull JourneyCancelledEvent event) {
		deadlines.cancel(key(event.getSession()));
	}

	@EventListener
	public void onSessionFailed(@NotNull JourneyFailedEvent event) {
		deadlines.cancel(key(event.getSession()));
	}

	@EventListener
	public void onSessionRemoved(@NotNull JourneySessionRemovedEvent event) {
		deadlines.cancel(key(event.getSession()));
	}

	/**
	 * The timeout passed: the session is cancelled, if it still runs, and published as timed out.
	 */
	@Override
	public void run(@NotNull Deadline deadline) {
		String sessionId = deadline.getSubject();
		JourneySession<?> timedOut = sessionService.withLock(sessionId, () -> cancel(sessionId));
		if (timedOut == null) return;

		long timeout = timeout(timedOut);
		Duration elapsed = Duration.between(timedOut.getLifecycle().getStartedAt(), timedOut.getLifecycle().getUpdatedAt());
		eventPublisher.publishEvent(new JourneySessionTimeoutEvent(timedOut, timeout, elapsed));
	}

	private void count(JourneySession<?> session, Instant answered) {
		long timeout = timeout(session);
		if (timeout <= 0) return;

		deadlines.set(new Deadline(key(session), TIMEOUT, session.getId(), answered.plusSeconds(timeout)));
	}

	private @Nullable JourneySession<?> cancel(String sessionId) {
		JourneySession<?> session = sessionService.findAny(sessionId).orElse(null);
		if (session == null) return null;

		JourneyStatus status = session.getLifecycle().getStatus();
		if (status != JourneyStatus.RUNNING && status != JourneyStatus.WAITING) return null;

		JourneyDefinition<Object> definition = definitionRegistry.get(session.getJourneyId()).orElse(null);
		if (definition == null) {
			sessionService.delete(session);
			return null;
		}

		return engine.cancel(session, definition);
	}

	private static long timeout(JourneySession<?> session) {
		return session.getPayload().getAttributes().get(JourneyKeys.TIMEOUT_SECONDS).orElse(0L);
	}

	private static String key(JourneySession<?> session) {
		return TIMEOUT + ":" + session.getJourneyId() + ":" + session.getParticipantId();
	}
}
