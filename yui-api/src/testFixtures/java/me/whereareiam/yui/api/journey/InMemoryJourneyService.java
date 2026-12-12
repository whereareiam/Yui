package me.whereareiam.yui.api.journey;

import me.whereareiam.yui.api.model.journey.JourneySignal;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import me.whereareiam.yui.api.model.journey.session.JourneySessionRequest;
import me.whereareiam.yui.api.type.journey.JourneyStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Journeys without Yui's engine: a started session runs until it is cancelled, and no step is ever entered. The
 * signals sent are kept, for a test to read.
 */
public final class InMemoryJourneyService implements JourneyService {
	private final Map<String, JourneySession<?>> sessions = new LinkedHashMap<>();
	private final List<JourneySignal> signals = new ArrayList<>();

	@Override
	public <S> @NotNull JourneySession<S> start(@NotNull JourneySessionRequest<S> request) {
		JourneySession<S> session = JourneySession.start("session-" + (sessions.size() + 1), request, "memory");
		sessions.put(session.getId(), session);

		return session;
	}

	@Override
	public <S> @NotNull JourneySession<S> signal(
			@NotNull String sessionId,
			@NotNull Class<S> stateType,
			@NotNull JourneySignal signal
	) {
		JourneySession<S> session = findSession(sessionId, stateType).orElseThrow();
		signals.add(signal);

		return session;
	}

	@Override
	public <S> @NotNull Optional<JourneySession<S>> findSession(@Nullable String sessionId, @NotNull Class<S> stateType) {
		return Optional.ofNullable(sessions.get(sessionId)).map(session -> typed(session, stateType));
	}

	@Override
	public <S> @NotNull Optional<JourneySession<S>> find(
			@NotNull String journeyId,
			long participantId,
			@NotNull Set<JourneyStatus> statuses,
			@NotNull Class<S> stateType
	) {
		return findAll(journeyId, statuses).stream()
				.filter(session -> session.getParticipantId() == participantId)
				.findFirst()
				.map(session -> typed(session, stateType));
	}

	@Override
	public @NotNull Collection<JourneySession<?>> findAll(@NotNull String journeyId, @NotNull Set<JourneyStatus> statuses) {
		return sessions.values().stream()
				.filter(session -> session.getJourneyId().equals(journeyId))
				.filter(session -> statuses.contains(session.getLifecycle().getStatus()))
				.toList();
	}

	@Override
	public boolean cancel(@Nullable String sessionId) {
		JourneySession<?> session = sessions.get(sessionId);
		if (session == null || session.getLifecycle().getStatus() == JourneyStatus.CANCELLED) return false;

		sessions.put(sessionId, session.ended(JourneyStatus.CANCELLED));

		return true;
	}

	/**
	 * @return the signals sent, in their order
	 */
	public @NotNull List<JourneySignal> signals() {
		return signals;
	}

	@SuppressWarnings("unchecked")
	private static <S> JourneySession<S> typed(JourneySession<?> session, Class<S> stateType) {
		session.getState(stateType);

		return (JourneySession<S>) session;
	}
}
