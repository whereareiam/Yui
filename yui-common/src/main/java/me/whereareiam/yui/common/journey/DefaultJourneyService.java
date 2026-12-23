package me.whereareiam.yui.common.journey;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.journey.JourneyService;
import me.whereareiam.yui.api.journey.definition.model.JourneyDefinition;
import me.whereareiam.yui.api.journey.model.JourneySignal;
import me.whereareiam.yui.api.journey.session.JourneySessionService;
import me.whereareiam.yui.api.journey.session.model.JourneyPosition;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import me.whereareiam.yui.api.journey.session.model.JourneySessionRequest;
import me.whereareiam.yui.api.journey.type.JourneyStatus;
import me.whereareiam.yui.common.journey.engine.JourneyEngine;
import me.whereareiam.yui.common.journey.position.JourneyPositions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * Yui's journeys as plugins use them: starts a member's journey unless one already runs, hands signals to it and
 * cancels it, each under the session's lock, with the definitions from the registry and the steps run by the engine.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultJourneyService implements JourneyService {
	private final @NotNull JourneyDefinitionRegistry definitionRegistry;
	private final @NotNull JourneySessionService sessionService;
	private final @NotNull JourneyEngine engine;
	private final @NotNull JourneyPositions positions;
	private final @NotNull JourneyTimeouts timeouts;

	@Override
	public <S> @NotNull JourneySession<S> start(@NotNull JourneySessionRequest<S> request) {
		JourneyDefinition<Object> definition = requireDefinition(request.getJourneyId());

		Optional<JourneySession<S>> existing = sessionService.find(
				request.getJourneyId(),
				request.getParticipantId(),
				EnumSet.of(JourneyStatus.RUNNING, JourneyStatus.WAITING),
				request.getStateType()
		);
		if (existing.isPresent()) return existing.get();

		positions.begin(request);
		JourneySession<S> session = sessionService.create(request, definition);
		JourneyPosition resumed = request.getResumedFrom();
		if (resumed == null) log.info("[Journeys] Started the {} journey of {}", request.getJourneyId(), request.getParticipantId());
		else log.info("[Journeys] Resumed the {} journey of {} at the step {}", request.getJourneyId(), request.getParticipantId(),
				resumed.getStepId());

		return sessionService.withLock(session.getId(), () -> resumed == null
				? engine.start(session, definition)
				: engine.resume(session, definition, resumed.getStepId()));
	}

	@Override
	public <S> @NotNull JourneySession<S> signal(
			@NotNull String sessionId,
			@NotNull Class<S> stateType,
			@NotNull JourneySignal signal
	) {
		return sessionService.withLock(sessionId, () -> {
			JourneySession<S> current = sessionService.findSession(sessionId, stateType)
					.orElseThrow(() -> new IllegalStateException("Journey session not found: " + sessionId));

			JourneyDefinition<Object> definition = requireDefinition(current.getJourneyId());
			positions.answered(current);
			timeouts.answered(current);

			return engine.signal(current, definition, signal);
		});
	}

	@Override
	public <S> @NotNull Optional<JourneySession<S>> findSession(
			@Nullable String sessionId,
			@NotNull Class<S> stateType
	) {
		return sessionService.findSession(sessionId, stateType);
	}

	@Override
	public <S> @NotNull Optional<JourneySession<S>> find(
			@NotNull String journeyId,
			long participantId,
			@NotNull Set<JourneyStatus> statuses,
			@NotNull Class<S> stateType
	) {
		return sessionService.find(journeyId, participantId, statuses, stateType);
	}

	@Override
	public @NotNull Collection<JourneySession<?>> findAll(
			@NotNull String journeyId,
			@NotNull Set<JourneyStatus> statuses
	) {
		return sessionService.findAll(journeyId, statuses);
	}

	@Override
	public boolean cancel(@Nullable String sessionId) {
		if (sessionId == null || sessionId.isBlank()) return false;

		return sessionService.withLock(sessionId, () -> {
			JourneySession<?> session = sessionService.findAny(sessionId).orElse(null);
			if (session == null) return false;

			JourneyDefinition<Object> definition = definitionRegistry.get(session.getJourneyId()).orElse(null);
			if (definition == null) {
				sessionService.delete(session);
				return true;
			}

			engine.cancel(session, definition);
			return true;
		});
	}

	@Override
	public @NotNull Optional<JourneyPosition> position(@NotNull String journeyId, long participantId) {
		return positions.get(journeyId, participantId);
	}

	@Override
	public @NotNull Collection<JourneyPosition> positions(@NotNull String journeyId) {
		return positions.of(journeyId);
	}

	private JourneyDefinition<Object> requireDefinition(String journeyId) {
		return definitionRegistry.get(journeyId)
				.orElseThrow(() -> new IllegalStateException("Unknown journey: " + journeyId));
	}
}
