package me.whereareiam.yui.common.journey.engine;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.journey.step.JourneyStepCompletedEvent;
import me.whereareiam.yui.api.event.journey.step.JourneyStepWaitingEvent;
import me.whereareiam.yui.api.journey.definition.model.JourneyDefinition;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import me.whereareiam.yui.api.journey.model.JourneyPolicyDecision;
import me.whereareiam.yui.api.journey.session.JourneySessionService;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;

/**
 * Follows the instructions of a journey's steps from one step on, until the journey waits for a signal, for a
 * decision of its configuration, or ends.
 */
@Slf4j
@RequiredArgsConstructor
final class JourneyRun {
	private final @NotNull JourneySessionService sessionService;
	private final @NotNull ApplicationEventPublisher eventPublisher;
	private final @NotNull JourneyEnding ending;
	private final @NotNull StepEntry entry;

	<S> @NotNull JourneySession<S> run(
			@NotNull JourneySession<S> session,
			@NotNull JourneyDefinition<Object> definition,
			@Nullable String stepId,
			@Nullable JourneyInstruction instruction
	) {
		JourneyInstruction first = instruction == null ? JourneyInstruction.waitForSignal() : instruction;

		return run(new Turn.Next<>(session, stepId, first, 0), definition);
	}

	private <S> @NotNull JourneySession<S> run(@NotNull Turn<S> begun, @NotNull JourneyDefinition<Object> definition) {
		Turn<S> turn = begun;
		while (!(turn instanceof Turn.Stop<S>))
			turn = switch (turn) {
				case Turn.Next<S> next -> follow(next, definition);
				case Turn.Deciding<S> deciding when deciding.getDecision().isDone() -> decide(deciding, definition);
				case Turn.Deciding<S> deciding -> await(deciding, definition);
				case Turn.Stop<S> stop -> stop;
			};

		return turn.getSession();
	}

	private <S> @NotNull Turn<S> decide(@NotNull Turn.Deciding<S> deciding, @NotNull JourneyDefinition<Object> definition) {
		JourneyPolicyDecision decision;
		try {
			decision = deciding.getDecision().join();
		} catch (CompletionException | CancellationException failure) {
			return undecided(deciding, definition, failure);
		}

		return entry.decided(deciding, decision, definition);
	}

	private <S> @NotNull Turn<S> undecided(
			@NotNull Turn.Deciding<S> deciding,
			@NotNull JourneyDefinition<Object> definition,
			@NotNull Throwable failure
	) {
		JourneySession<S> session = deciding.getSession();
		log.warn("[Journeys] Could not decide on the step {} of the {} journey of {}",
				deciding.getStepId(), session.getJourneyId(), session.getParticipantId(), failure);

		return ending.fail(session, definition);
	}

	// Leaves the journey where it is, and goes on from there once decided, unless it moved or ended meanwhile.
	private <S> @NotNull Turn<S> await(@NotNull Turn.Deciding<S> deciding, @NotNull JourneyDefinition<Object> definition) {
		JourneySession<S> left = deciding.getSession();
		deciding.getDecision().whenComplete((decision, failure) -> {
			if (stands(left)) sessionService.withLock(left.getId(), () -> {
				if (stands(left)) run(deciding, definition);
			});
		});

		return new Turn.Stop<>(left);
	}

	private boolean stands(@NotNull JourneySession<?> left) {
		return sessionService.findAny(left.getId())
				.filter(now -> now.getLifecycle().getUpdatedAt().equals(left.getLifecycle().getUpdatedAt()))
				.filter(now -> Objects.equals(now.getLifecycle().getCurrentStepId(), left.getLifecycle().getCurrentStepId()))
				.isPresent();
	}

	private <S> @NotNull Turn<S> follow(@NotNull Turn.Next<S> next, @NotNull JourneyDefinition<Object> definition) {
		JourneySession<S> session = next.getSession();
		if (next.getDepth() > JourneyEngine.MAX_TRANSITION_DEPTH) return ending.fail(session, definition);

		return switch (next.getInstruction().getType()) {
			case WAIT, IGNORE -> waitForSignal(session, next.getStepId());
			case NEXT -> forward(next, definition);
			case GOTO -> jump(next, definition);
			case COMPLETE -> {
				publishStepCompleted(session, next.getStepId());
				yield ending.complete(session, definition);
			}
			case CANCEL -> ending.cancel(session, definition);
			case FAIL -> ending.fail(session, definition);
		};
	}

	private <S> @NotNull Turn<S> waitForSignal(@NotNull JourneySession<S> session, @Nullable String stepId) {
		JourneySession<S> waiting = session.waiting();
		sessionService.save(waiting);
		if (stepId != null && !stepId.isBlank()) eventPublisher.publishEvent(new JourneyStepWaitingEvent(waiting, stepId));

		return new Turn.Stop<>(waiting);
	}

	private <S> @NotNull Turn<S> forward(@NotNull Turn.Next<S> next, @NotNull JourneyDefinition<Object> definition) {
		publishStepCompleted(next.getSession(), next.getStepId());
		String nextStepId = definition.nextStepIdAfter(next.getStepId());
		if (nextStepId == null) return ending.complete(next.getSession(), definition);

		return entry.enter(next.getSession(), definition, nextStepId, next.getDepth() + 1);
	}

	private <S> @NotNull Turn<S> jump(@NotNull Turn.Next<S> next, @NotNull JourneyDefinition<Object> definition) {
		publishStepCompleted(next.getSession(), next.getStepId());
		String target = next.getInstruction().getStepId();
		if (target == null || entry.isNotValidStep(definition, target)) return ending.fail(next.getSession(), definition);

		return entry.enter(next.getSession(), definition, target, next.getDepth() + 1);
	}

	private void publishStepCompleted(@NotNull JourneySession<?> session, @Nullable String stepId) {
		if (stepId == null || stepId.isBlank()) return;

		eventPublisher.publishEvent(new JourneyStepCompletedEvent(session, stepId));
	}
}
