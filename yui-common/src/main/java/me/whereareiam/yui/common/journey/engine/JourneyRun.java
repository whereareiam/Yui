package me.whereareiam.yui.common.journey.engine;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.journey.step.JourneyStepCompletedEvent;
import me.whereareiam.yui.api.event.journey.step.JourneyStepWaitingEvent;
import me.whereareiam.yui.api.journey.session.JourneySessionService;
import me.whereareiam.yui.api.model.journey.JourneyInstruction;
import me.whereareiam.yui.api.model.journey.definition.JourneyDefinition;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Follows the instructions of a journey's steps from one step on, until the journey waits for a signal or ends.
 */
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
		Turn<S> turn = new Turn.Next<>(session, stepId, first, 0);
		while (turn instanceof Turn.Next<S> next)
			turn = follow(next, definition);

		return turn.getSession();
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
