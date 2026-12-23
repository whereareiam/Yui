package me.whereareiam.yui.api.journey;

import me.whereareiam.yui.api.journey.model.JourneySignal;
import me.whereareiam.yui.api.journey.session.model.JourneyPosition;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import me.whereareiam.yui.api.journey.session.model.JourneySessionRequest;
import me.whereareiam.yui.api.journey.type.JourneyStatus;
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
 * signals sent are kept, for a test to read, and a test places the positions it wants Yui to report.
 */
public final class InMemoryJourneyService implements JourneyService {
	private final Map<String, JourneySession<?>> sessions = new LinkedHashMap<>();
	private final List<JourneySignal> signals = new ArrayList<>();
	private final Map<String, JourneyPosition> positions = new LinkedHashMap<>();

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
		positions.remove(key(session.getJourneyId(), session.getParticipantId()));

		return true;
	}

	@Override
	public @NotNull Optional<JourneyPosition> position(@NotNull String journeyId, long participantId) {
		return Optional.ofNullable(positions.get(key(journeyId, participantId)));
	}

	@Override
	public @NotNull Collection<JourneyPosition> positions(@NotNull String journeyId) {
		return positions.values().stream().filter(position -> position.getJourneyId().equals(journeyId)).toList();
	}

	/**
	 * Reports a position, as Yui keeps one for a running journey.
	 *
	 * @param position the position, replacing the one of its journey and member
	 */
	public void place(@NotNull JourneyPosition position) {
		positions.put(key(position.getJourneyId(), position.getParticipantId()), position);
	}

	private static String key(String journeyId, long participantId) {
		return journeyId + ':' + participantId;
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
