package me.whereareiam.yui.common.journey.position;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.journey.session.JourneySessionRemovedEvent;
import me.whereareiam.yui.api.event.journey.step.JourneyStepEnteredEvent;
import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import me.whereareiam.yui.api.model.journey.session.JourneySessionRequest;
import me.whereareiam.yui.api.persistence.core.JourneyPositionPersistence;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where each running journey stands: kept in memory and, where Yui has a database, in {@code yui_journey_positions},
 * so that it outlives a restart. A journey gets its position when it enters its first step, moves with every step,
 * takes the time of the member's every answer, and loses it when it ends. A journey put aside because its plugin
 * stopped keeps it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JourneyPositions {
	private final @NotNull ObjectProvider<JourneyPositionPersistence> persistence;
	private final @NotNull Clock clock;
	private final Map<String, JourneyPosition> positions = new ConcurrentHashMap<>();
	// When each journey began and was last answered, before its first step names its position.
	private final Map<String, Times> times = new ConcurrentHashMap<>();

	/**
	 * Reads the positions kept in the database, as Yui starts and before any plugin does.
	 */
	@PostConstruct
	public void load() {
		JourneyPositionPersistence kept = persistence.getIfAvailable();
		if (kept == null) return;

		kept.all().forEach(position -> positions.put(key(position.getJourneyId(), position.getParticipantId()), position));
		if (!positions.isEmpty()) log.info("[Journeys] {} journeys were running when Yui stopped", positions.size());
	}

	/**
	 * A journey begins: a new one now, a resumed one at the times it kept.
	 */
	public void begin(@NotNull JourneySessionRequest<?> request) {
		JourneyPosition resumed = request.getResumedFrom();
		Instant now = clock.instant();
		Times began = resumed == null ? new Times(now, now) : new Times(resumed.getStartedAt(), resumed.getAnsweredAt());

		times.put(key(request.getJourneyId(), request.getParticipantId()), began);
	}

	/**
	 * The member answered: what reminders and deadlines count from starts again.
	 */
	public void answered(@NotNull JourneySession<?> session) {
		String key = key(session.getJourneyId(), session.getParticipantId());
		Instant now = clock.instant();
		times.computeIfPresent(key, (ignored, kept) -> new Times(kept.startedAt(), now));

		JourneyPosition current = positions.get(key);
		if (current != null) keep(current.withAnsweredAt(now));
	}

	@EventListener
	public void onStepEntered(@NotNull JourneyStepEnteredEvent event) {
		JourneySession<?> session = event.getSession();
		String key = key(session.getJourneyId(), session.getParticipantId());
		Instant now = clock.instant();
		Times kept = times.getOrDefault(key, new Times(now, now));
		log.debug("[Journeys] The {} journey of {} is at the step {}",
				session.getJourneyId(), session.getParticipantId(), event.getStepId());

		keep(new JourneyPosition(session.getJourneyId(), session.getParticipantId(), event.getStepId(),
				kept.startedAt(), kept.answeredAt()));
	}

	@EventListener
	public void onRemoved(@NotNull JourneySessionRemovedEvent event) {
		remove(event.getSession().getJourneyId(), event.getSession().getParticipantId());
	}

	/**
	 * Forgets a position whose journey cannot be resumed.
	 */
	public void remove(@NotNull String journeyId, long participantId) {
		String key = key(journeyId, participantId);
		times.remove(key);
		if (positions.remove(key) == null) return;

		JourneyPositionPersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.remove(journeyId, participantId);
	}

	/**
	 * @return when the member last answered a journey that began, or when it began before they did
	 */
	public @NotNull Optional<Instant> answeredAt(@NotNull String journeyId, long participantId) {
		return Optional.ofNullable(times.get(key(journeyId, participantId))).map(Times::answeredAt);
	}

	public @NotNull Optional<JourneyPosition> get(@NotNull String journeyId, long participantId) {
		return Optional.ofNullable(positions.get(key(journeyId, participantId)));
	}

	public @NotNull Collection<JourneyPosition> of(@NotNull String journeyId) {
		return positions.values().stream().filter(position -> position.getJourneyId().equals(journeyId)).toList();
	}

	public @NotNull List<JourneyPosition> all() {
		return List.copyOf(positions.values());
	}

	private void keep(JourneyPosition position) {
		positions.put(key(position.getJourneyId(), position.getParticipantId()), position);

		JourneyPositionPersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.save(position);
	}

	private static String key(String journeyId, long participantId) {
		return journeyId + ':' + participantId;
	}

	private record Times(@NotNull Instant startedAt, @NotNull Instant answeredAt) {
	}
}
